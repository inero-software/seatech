import {
  Component,
  HostListener,
  inject,
  OnDestroy,
  OnInit,
  signal,
  WritableSignal,
} from '@angular/core';
import { LayoutWithHeaderComponent } from '../layout-with-header/layout-with-header.component';
import { ButtonModule } from 'primeng/button';
import { StepperModule } from 'primeng/stepper';
import { ShipDataComponent } from './ship-data/ship-data.component';
import { ShipDetailsComponent } from './ship-details/ship-details.component';
import { CostsFormComponent } from './costs-form/costs-form.component';
import {
  EMPTY_INVOICE_DUES,
  EntryDTO,
  InvoiceDues,
  NoaDTO,
  SERVICES_FORM_MOCK,
  SHIP_DETAILS_FORM_MOCK,
  SHIP_FORM_MOCK,
  ShipDTO,
  ShipType,
} from './models/form-models';
import { ToastModule } from 'primeng/toast';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ActivatedRoute, Router } from '@angular/router';
import {
  FormBuilder,
  FormGroup,
  FormsModule,
  Validators,
} from '@angular/forms';
import { NoaValidators } from '../../validators/noa-validators';
import { NoaApiService } from '../../services/noa-api.service';
import { DateValidators } from '../../validators/date-validators';
import { NoaState, CargoOperations } from '../../models/noa.model';
import { environment } from '../../../environments/environment';
import { ComponentCanDeactivate } from '../../guards/pending-changes.guard';
import {
  cloneProvision,
  cloneProvisions,
  costTypeToProvision,
  Provision,
  ProvisionDTO,
  ProvisionQuantity,
} from '../../models/provision.model';
import { CostTypeApiService } from '../../services/cost-type-api.service';
import {
  CostCategory,
  CostTypeDTO,
  CostTypeTag,
} from '../../models/cost-type.model';
import {debounceTime, finalize, firstValueFrom, Observable, Subscription} from 'rxjs';
import { toObservable } from '@angular/core/rxjs-interop';
import { PriceCalculationService } from '../../services/pricecalc/price-calculation.service';
import { AuthService } from '../../services/auth.service';
import { CalendarComponent } from '../calendar/calendar.component';
import { DialogModule } from 'primeng/dialog';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { KeyValuePipe, NgForOf, NgIf } from '@angular/common';
import { NoaDifferenceListComponent } from './noa-difference-list/noa-difference-list.component';
import { NoaBottomBarComponent } from './noa-bottom-bar/noa-bottom-bar.component';
import { Quay } from '../../models/quay.model';
import { UserNotificationService } from '../../services/user-notification.service';
import {
  translate,
  TranslocoDirective,
  TranslocoService,
} from '@jsverse/transloco';
import { NoaInvoiceDialogComponent } from './noa-invoice-dialog/noa-invoice-dialog.component';
import { NoaDifferenceService } from '../../services/noa-difference.service';
import { FormAction, NoaFormAction } from './models/noa-action';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { Store } from '@ngrx/store';
import { selectQuay } from '../../store/quays/quays.reducer';
import { selectPortContactEmail } from '../../store/info/info.reducer';
import { AssignIssuerDialogComponent } from "./assign-issuer-dialog/assign-issuer-dialog.component";
import { purposeOfCallToEnum, purposeOfCallToTranslation, PurposeOptions } from './models/purpose-of-call';
import { EntriesTableSidebarComponent } from "./entries-table-sidebar/entries-table-sidebar.component";
import { daysBetween, validDate } from '../../utils/date-utils';
import { CheckboxModule } from "primeng/checkbox";
import { InvoiceDuesService } from '../../services/pricecalc/invoice-dues.service';
import { ShippingDuesEvaluationService } from '../../services/pricecalc/shipping-dues-evaluation.service';

const MAX_STEP = 3;

@Component({
  selector: 'app-noa',
  standalone: true,
  imports: [
    LayoutWithHeaderComponent,
    ButtonModule,
    StepperModule,
    ShipDataComponent,
    ShipDetailsComponent,
    CostsFormComponent,
    ToastModule,
    CalendarComponent,
    DialogModule,
    FormsModule,
    InputTextareaModule,
    NgIf,
    NgForOf,
    NoaBottomBarComponent,
    NoaDifferenceListComponent,
    TranslocoDirective,
    NoaInvoiceDialogComponent,
    KeyValuePipe,
    ConfirmDialogModule,
    AssignIssuerDialogComponent,
    EntriesTableSidebarComponent,
    CheckboxModule
  ],
  templateUrl: './noa.component.html',
  styleUrl: './noa.component.scss',
  providers: [ConfirmationService, MessageService],
})
export class NoaComponent implements OnInit, OnDestroy, ComponentCanDeactivate {
  private noaApiService = inject(NoaApiService);
  private store = inject(Store);
  private costTypeApiService = inject(CostTypeApiService);
  private invoiceDuesService = inject(InvoiceDuesService);
  private shippingDuesEvaluationSerice = inject(ShippingDuesEvaluationService);
  private messageService = inject(MessageService);
  private confirmationService = inject(ConfirmationService);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private fb = inject(FormBuilder);
  private authService = inject(AuthService);
  private userNotificationService = inject(UserNotificationService);
  private translocoService = inject(TranslocoService);
  private noaDifferenceService = inject(NoaDifferenceService);

  // forms
  shipData!: FormGroup;
  shipDetails!: FormGroup;
  servicesData!: FormGroup;
  calendarData!: FormGroup;

  // data
  allCostTypes: WritableSignal<CostTypeDTO[]> = signal([]); // Only used to store everything fetched for possible upcoming translations

  availableCommodities: WritableSignal<CostTypeDTO[]> = signal([]);
  selectedCommodities: WritableSignal<Provision[]> = signal([]);

  availableServices: WritableSignal<Provision[]> = signal([]);
  selectedServices: WritableSignal<Provision[]> = signal([]);
  quays: WritableSignal<Quay[]> = signal([]);
  portContactEmail: string = '';

  $selectedCommodities = toObservable(this.selectedCommodities);
  $selectedServices = toObservable(this.selectedServices);

  invoiceDues = EMPTY_INVOICE_DUES;

  formattedDifferences: { [bid: string]: { [key: string]: { original: any; edited: any } } } = {};
  formattedHistoricalDifferences: { [bid: string]: { [key: string]: { original: any; edited: any } } } = {};

  previousVersions: NoaDTO | undefined;
  comment: string = '';
  ispsFeeByCurrency!: {[currency: string]: CostTypeDTO};
  issuerFullName: string | null = '';

  currentNoa!: NoaDTO;
  selectedEntry!: WritableSignal<EntryDTO>;
  originalNoa: NoaDTO | null = null;
  subs: Subscription[] = [];
  auxEntryData: {services: Provision[], commodities: Provision[], unchanged: boolean}[] = [];
  multipleEntry: boolean = false;
  initialized: boolean = false;

  // dialogs
  displayInvoiceDialog = false;
  displayRejectionDialog = false;
  displayAssignIssuerDialog = false;
  displayEntriesSidebar = false;

  // state
  awaiting = signal(false);
  readonly = signal(false);
  currentStep = 0;
  canEditCargoAmountOnly = false;
  automaticallyManagedServiceTags: WritableSignal<CostTypeTag[]> = signal([]);

  // actions
  formActions: { [key in NoaFormAction]: FormAction } = {
    [NoaFormAction.BACK]: {
      onclick: () => this.previousStep(),
      disabled: () => false,
      visible: () => this.currentStep > 0,
    },
    [NoaFormAction.REJECT]: {
      onclick: () => this.rejectNoa(),
      disabled: () => this.currentFormInvalid() || this.awaiting(),
      visible: () =>
        this.isPortCoordinator() &&
        this.originalNoa !== null &&
        this.selectedEntry().state === NoaState.SUBMITTED,
    },
    [NoaFormAction.REMOVE]: {
      onclick: () => this.removeNoa(),
      disabled: () => this.awaiting(),
      visible: () =>
        this.selectedEntry().state === NoaState.AUTO_DRAFT &&
        this.authService.checkIfContainsRoles(['PORT_COORDINATOR']),
    },
    [NoaFormAction.VERIFY]: {
      onclick: () => this.verify(),
      disabled: () => this.currentFormInvalid() || this.awaiting(),
      visible: () =>
        this.selectedEntry().state === NoaState.NOTICED_ABT_DEPARTURE &&
        this.authService.checkIfContainsRoles(['PORT_COORDINATOR']),
    },
    [NoaFormAction.COMPLETE]: {
      onclick: () => this.completeNoa(),
      disabled: () =>
        this.currentFormInvalid() || this.awaiting() || this.isEdited(),
      visible: () =>
        this.selectedEntry().state === NoaState.VERIFIED &&
        this.authService.checkIfContainsRoles(['PORT_CONTROLLER']),
    },
    [NoaFormAction.CANCEL]: {
      onclick: () => this.cancelNoa(),
      disabled: () =>
        this.currentFormInvalid() || this.awaiting() || this.isEdited(),
      visible: () =>
      (
        // Can be cancelled by the issuer before arrival
        this.authService.checkIfContainsRoles(['SHIPPING_AGENT', 'SHIP_ADMIN']) &&
        this.authService.getUserId() === this.selectedEntry().issuer &&
        this.selectedEntry().state !== undefined &&
        !this.selectedEntry().aisArrival &&
        !this.selectedEntry().aisDeparture &&
        [NoaState.PRIVATE, NoaState.SUBMITTED, NoaState.CONFIRMED, NoaState.REJECTED].includes(this.selectedEntry().state)
      ) || (
        // Can be cancelled by the port coordinator before verification
        this.originalNoa !== null &&
        this.authService.checkIfContainsRoles(['PORT_COORDINATOR']) &&
        this.selectedEntry()?.state !== undefined &&
        [NoaState.AUTO_DRAFT, NoaState.SUBMITTED, NoaState.CONFIRMED, NoaState.REJECTED, NoaState.NOTICED_ABT_DEPARTURE].includes(this.selectedEntry().state)
      )
    },
    [NoaFormAction.NEXT]: {
      onclick: () => this.nextStep(),
      disabled: () => this.currentFormInvalid(),
      visible: () => this.currentStep < MAX_STEP,
    },
    [NoaFormAction.SAVE_DRAFT]: {
      onclick: () => this.saveDraft(),
      disabled: () => this.currentFormInvalid() || this.awaiting(),
      visible: () => {
        let stateAllows = this.originalNoa
          ? this.selectedEntry().state === NoaState.PRIVATE
          : true;
        return this.currentStep === MAX_STEP && stateAllows;
      },
    },
    [NoaFormAction.SUBMIT]: {
      onclick: () => this.submit(),
      disabled: () =>
        (this.currentFormInvalid() || this.awaiting() || this.readonly()) &&
        !(this.originalNoa !== null &&
        this.authService.canEditCargoAmountOnly(this.selectedEntry())),
      visible: () =>
        this.selectedEntry().state !== NoaState.CANCELLED &&
        this.selectedEntry().state !== NoaState.NOTICED_ABT_DEPARTURE &&
        !this.authService.checkIfContainsRoles(['VIEW_ONLY']) &&
        (this.currentStep === MAX_STEP ||
          (
            this.originalNoa !== null &&
            this.authService.canEditCargoAmountOnly(this.selectedEntry())
          )
        )
    },
    [NoaFormAction.SAVE]: {
      onclick: () => this.submit(true),
      disabled: () =>
        (this.currentFormInvalid() || this.awaiting() || this.readonly()),
      visible: () =>
        this.originalNoa !== null &&
        this.selectedEntry().state === NoaState.CONFIRMED &&
        this.isPortCoordinator(),
    },
    [NoaFormAction.CONFIRM]: {
      onclick: () => this.confirm(),
      disabled: () =>
        this.currentFormInvalid() || this.awaiting() ||
        (
          this.isEdited() &&
          this.authService.getUserId() !== this.selectedEntry().issuer
        ) ||
        !this.calendarData.get('quayBid')?.value ||
        !this.calendarData.get('bollardFrom')?.value ||
        !this.calendarData.get('bollardTo')?.value,
      visible: () =>
        (this.currentStep === MAX_STEP || this.hasAnyHistoricalDifferences()) &&
        this.originalNoa !== null &&
        this.isPortCoordinator() &&
        this.selectedEntry().state == NoaState.SUBMITTED,
    },
    [NoaFormAction.MARK_AS_DEPARTED]: {
      onclick: () => this.markAsDeparted(),
      disabled: () =>
          this.currentFormInvalid() || this.awaiting() || this.isEdited() ||
          !this.originalNoa?.entries.find(e => e.bid === this.selectedEntry().bid)?.aisArrival ||
          !this.originalNoa?.entries.find(e => e.bid === this.selectedEntry().bid)?.aisDeparture,
      visible: () =>
        this.isPortCoordinator() &&
        this.selectedEntry().state === NoaState.CONFIRMED,
    },
    [NoaFormAction.ASSIGN_ISSUER]: {
      onclick: () => this.displayAssignIssuerDialog = true,
      disabled: () => this.awaiting(),
      visible: () =>
        this.selectedEntry().state === NoaState.AUTO_DRAFT &&
        this.authService.checkIfContainsRoles(['PORT_COORDINATOR']),
    },
    [NoaFormAction.CANCEL_VERIFICATION]: {
      onclick: () => this.cancelVerification(),
      disabled: () =>
        this.awaiting(),
      visible: () =>
        this.selectedEntry().state === NoaState.VERIFIED &&
        this.authService.checkIfContainsRoles(['PORT_CONTROLLER']),
    },
  };

  protected readonly actions = NoaFormAction;

  constructor() {
    this.subs.push(this.$selectedServices.subscribe(this.updateCostsSummary.bind(this)));
    this.subs.push(this.$selectedCommodities.subscribe(this.updateCostsSummary.bind(this)));

    this.setupDiffWatcher(this.$selectedServices, () => this.originalNoa, diff => this.formattedDifferences = diff);
    this.setupDiffWatcher(this.$selectedCommodities, () => this.originalNoa, diff => this.formattedDifferences = diff);
  }

  ngOnInit() {
    this.initEmptyForms();
    this.selectedEntry = signal(null as any);
    this.updateCurrentNoaAndSelectedEntry();

    this.subs.push(
      this.activatedRoute.queryParams.subscribe((queryParams: any) => this.loadNoa(queryParams['bid'], queryParams['entryNumber']))
    );
    this.subs.push(
      this.translocoService.langChanges$.subscribe(this.updateCostTypesTranslations.bind(this))
    );
  }

  removeNoa() {
    const bid = this.originalNoa?.bid;

    if (bid !== undefined) {
      this.confirmationService.confirm({
        header: translate('noa.removalHeader'),
        accept: () =>
          this.noaApiService.removeNoa(bid).subscribe({
            next: () => {
              this.exitWithMessageIfNoEditedEntries('noa.removal_successful');
            },
            error: () => {
              this.messageService.add({severity: 'error', summary: translate('noa.removal_error')});
            }
          })
      });
    }

  }

  exitWithMessageIfNoEditedEntries(successMessageKey: string, exit = true) {
    if (this.anyOtherEntryChanged()) {
      this.messageService.add({severity: 'info', summary: translate('noa.unsaved_changes')});
      this.messageService.add({severity: 'success', summary: translate(successMessageKey)});
      this.currentStep = 0;
      this.displayEntriesSidebar = true;
      this.awaiting.set(false);
    } else if (exit) {
      this.exitWithMessage(translate(successMessageKey), 'success');
    } else {
      this.messageService.add({severity: 'success', summary: translate(successMessageKey)});
      this.awaiting.set(false);
    }
    this.auxEntryData[this.getSelectedEntryIndex()].unchanged = true;
  }

  updateCostTypesTranslations() {
    this.awaiting.set(true);
    this.costTypeApiService.updateTranslations(this.allCostTypes())
      .pipe(finalize(() => this.awaiting.set(false)))
      .subscribe();
  }

  loadNoa(bid: string, entryNumber?: number) {
    let costTypesInitPromise = this.initAvailableCostTypes(bid);
    if (bid === undefined) {
      this.checkNewNoaRoles();
      // If the user is editing a noa, the issuer name is already set
      this.issuerFullName = this.authService.getUserFirstAndLastName();
      this.initialized = true;
    } else {
      this.initNoa(bid, costTypesInitPromise, entryNumber);
    }

    this.store.select(selectQuay).subscribe((quays) => this.quays.set(quays));
    this.store.select(selectPortContactEmail).subscribe((email) => this.portContactEmail = email);
  }

  private initNoa(noaBid: string, costTypesInitPromise: Promise<void>, entryNumber?: number) {
    this.userNotificationService.removeNotificationIfExists(noaBid);
    this.noaApiService.getNoaRequest(noaBid).subscribe({
      next: (noaWithChanges) => {
        costTypesInitPromise.then(() => {
          this.initEditingNoa(noaWithChanges.noa, entryNumber);
          this.previousVersions = noaWithChanges.previousVersion;
          this.updateHistoricalDifferences();
          this.issuerFullName = this.selectedEntry().issuerFullName;
          this.updateCurrentNoaAndSelectedEntry(true, entryNumber);
          this.checkEditingIssuer();
          this.multipleEntry = noaWithChanges.noa.multipleEntry;
          this.initialized = true;
        });
      },
      error: () =>
        this.exitWithMessage(
          this.translocoService.translate('noa.cantEdit'),
          'error'
        ),
    });
  }

  nextStep() {
    this.currentStep = Math.min(this.currentStep + 1, MAX_STEP);
  }

  previousStep() {
    this.currentStep = Math.max(this.currentStep - 1, 0);
  }

  currentFormInvalid() {
    let form = [this.shipData, this.shipDetails, this.servicesData, null][
      this.currentStep
    ];
    return form ? form.invalid : false;
  }

  hasOtherEntryDifferences(): boolean {
    let currentBerthNumber = this.currentNoa.entries.find(
        (e) => e.berthNumber === this.selectedEntry().berthNumber
    )?.berthNumber;
    return Object.keys(this.formattedDifferences).some(key =>
        key !== currentBerthNumber &&
        key !== '_noa' &&
        Object.keys(this.formattedDifferences[key] || {}).length > 0
    );
  }

  anyOtherEntryChanged() {
    const currentEntryIndex = this.getSelectedEntryIndex();
    return this.auxEntryData.some((e, idx) => !e.unchanged && idx !== currentEntryIndex);
  }

  checkEditingIssuer() {
    if (!this.authService.canEditEntry(this.selectedEntry())) {
      this.canEditCargoAmountOnly = this.authService.canEditCargoAmountOnly(this.selectedEntry());

      this.readonly.set(true);
      this.shipData.disable();
      this.shipDetails.disable();
      this.servicesData.disable();
      this.calendarData.disable();

      if (this.canEditCargoAmountOnly) {
        this.currentStep = 1;
      }
    } else {
      this.readonly.set(false);
      this.shipData.enable();
      if (!this.isPortCoordinator()) {
        this.shipData.get('aisArrival')?.disable();
        this.shipData.get('aisDeparture')?.disable();
      }
      this.shipDetails.enable();
      this.servicesData.enable();
      this.calendarData.enable();
    }
  }

  checkNewNoaRoles() {
    if (!this.authService.isNoaCreator()) {
      this.exitWithMessage(translate('noa.cantCreate'), 'error');
    }
  }

  initEmptyForms() {
    this.shipData = this.getShipDataForm();
    this.shipDetails = this.getShipDetailsForm();
    this.servicesData = this.getServicesDataForm();
    this.calendarData = this.getCalendarDataForm();
    this.setupDiffWatcher(this.shipData.valueChanges, () => this.originalNoa, diff => this.formattedDifferences = diff);
    this.setupDiffWatcher(this.shipDetails.valueChanges, () => this.originalNoa, diff => this.formattedDifferences = diff);
    this.setupDiffWatcher(this.servicesData.valueChanges, () => this.originalNoa, diff => this.formattedDifferences = diff);
    this.setupExternalCraneUsageManagement();
  }

  private getShipDataForm(): FormGroup {
    return this.fb.group(
      {
        imo: ['', [Validators.required, NoaValidators.imo]],
        vesselName: [
          '',
          [
            Validators.required,
            Validators.minLength(2),
            Validators.maxLength(255),
          ],
        ],
        shipType: [null, [Validators.required]],
        shipTypeOther: [
          '',
          [
            Validators.minLength(2),
            Validators.maxLength(255),
          ],
        ],
        nationalityCode: [
          '',
          [Validators.required, Validators.pattern(/^[A-Z]{2}$/)],
        ],
        ownerName: [
          '',
          [
            Validators.required,
            Validators.minLength(2),
            Validators.maxLength(255),
          ],
        ],
        maxDraftArrival: [null, [Validators.required, Validators.min(0)]],
        maxDraftDeparture: [null, [Validators.required, Validators.min(0)]],
        grossTonnage: [null, [Validators.required, Validators.min(0)]],
        netTonnage: [null, [Validators.required, Validators.min(0)]],
        deadweight: [null, [Validators.required, Validators.min(0)]],
        length: [null, [Validators.required, Validators.min(0)]],
        eta: ['', [Validators.required]],
        etd: ['', [Validators.required]],
        aisArrival: [{value: null, disabled: !this.isPortCoordinator()}],
        aisDeparture: [{value: null, disabled: !this.isPortCoordinator()}],
        callSign: ['', [Validators.required, Validators.maxLength(50)]],
        nextPort: ['', [Validators.required, Validators.maxLength(255)]],
      },
      { validators: [
        DateValidators.earlierThan('eta', 'etd', 'estimatedEarlierThan'),
        DateValidators.earlierThan('aisArrival', 'aisDeparture', 'aisEarlierThan'),
      ]}
    );
  }

  private getShipDetailsForm(): FormGroup {
    return this.fb.group(
      {
        purposeOfCall: ['', [Validators.required]],
        lastPort: ['', [Validators.required, Validators.maxLength(255)]],
      },
      {
        validators: [
          NoaValidators.purposeMatchesSelectedCommodities(this.selectedCommodities),
        ]
      }
    );
  }

  private getServicesDataForm(): FormGroup {
    return this.fb.group({
      cargoOperations: [null, [Validators.required]],
      cargoOperationsNotes: [''],
      remarks: [''],
      services: [],
    });
  }

  private getCalendarDataForm(): FormGroup {
    return this.fb.group({
      bollardFrom: [null],
      bollardTo: [null],
      quayBid: [null],
      state: [NoaState.SUBMITTED],
    });
  }

  initOriginalForms() {
    if (this.originalNoa) {
      this.populateShipData(this.originalNoa.ship, this.selectedEntry());
      this.populateShipDetails(this.selectedEntry());
      this.populateServicesData(this.selectedEntry());
      this.populateCalendarData(this.selectedEntry(), this.selectedEntry().state);
    }
  }

  private populateShipData(ship: ShipDTO, entry: EntryDTO, emitDiffEvents: boolean = true) {
    this.shipData.patchValue({
      imo: ship.imo,
      vesselName: ship.name,
      nationalityCode: ship.nationalityCode,
      ownerName: ship.owner,
      maxDraftArrival: entry.maxDraftArrival,
      maxDraftDeparture: entry.maxDraftDeparture,
      grossTonnage: ship.grossTonnage,
      netTonnage: ship.netTonnage,
      deadweight: ship.deadweight,
      eta: validDate(entry.eta) ? new Date(entry.eta) : null,
      etd: validDate(entry.etd) ? new Date(entry.etd) : null,
      aisArrival: validDate(entry.aisArrival) ? new Date(entry.aisArrival!) : null,
      aisDeparture: validDate(entry.aisDeparture) ? new Date(entry.aisDeparture!) : null,
      callSign: ship.callSign,
      nextPort: entry.nextPort,
      shipType: ship.shipType,
      shipTypeOther: ship.shipTypeOther,
      length: ship.length,
    }, {
      emitEvent: emitDiffEvents,
    });
  }

  private populateShipDetails(entry: EntryDTO, emitDiffEvents: boolean = true) {
    let purposeTranslation = purposeOfCallToTranslation(entry.purpose as PurposeOptions);
    this.shipDetails.patchValue({
      purposeOfCall: purposeTranslation || entry.purpose,
      lastPort: entry.lastPort,
    }, {
      emitEvent: emitDiffEvents,
    });
  }

  private populateServicesData(entry: EntryDTO, emitDiffEvents: boolean = true) {
    this.servicesData.patchValue({
      cargoOperations: entry.cargoOperations,
      cargoOperationsNotes: entry.cargoOperationsNotes,
      remarks: entry.remarks,
    }, {
      emitEvent: emitDiffEvents,
    });
  }

  private populateCalendarData(entry: EntryDTO, state?: NoaState, emitDiffEvents: boolean = true) {
    this.calendarData.patchValue({
      bollardFrom: entry.bollardFrom,
      bollardTo: entry.bollardTo,
      quayBid: entry.quayBid,
      state: state,
    }, {
      emitEvent: emitDiffEvents,
    });
  }

  getMostPreciseInvoiceDues(): InvoiceDues {

    if (this.originalNoa == null || this.isEdited()) {
      return this.invoiceDues;
    }

    let originalEntry = this.originalNoa.entries.find(
      (e) => e.berthNumber === this.selectedEntry()?.berthNumber
    );

    return originalEntry?.invoiceDues
        ?  originalEntry.invoiceDues
        :  this.invoiceDues;
  }

  rememberAuxEntryData() {
    let oldIndex = this.getSelectedEntryIndex()
    let oldEntryBerthNumber = this.currentNoa.entries[oldIndex].berthNumber || '';
    if (oldIndex >= 0) {
      this.auxEntryData[oldIndex] = {
        commodities: this.selectedCommodities(),
        services: this.selectedServices(),
        unchanged: !this.formattedDifferences.hasOwnProperty(oldEntryBerthNumber),
      };
    }
  }

  loadAuxEntryData(entry: EntryDTO) {
    let newIndex = this.currentNoa.entries.findIndex((e) => e.berthNumber === entry.berthNumber);

    if (newIndex >= 0) {
      let auxData = this.auxEntryData[newIndex];
      this.selectedCommodities.set(auxData.commodities);
      this.selectedServices.set(auxData.services);
    }
  }

  selectEntry(entry: EntryDTO, rememberCurrent: boolean = true) {
    if (rememberCurrent) {
      this.rememberAuxEntryData();
    }
    this.loadAuxEntryData(entry);
    this.copyAuxiliaryEntryData(entry);
    this.selectedEntry.set(entry);
    this.populateShipData(this.currentNoa!.ship, entry, false);
    this.populateShipDetails(entry, false);
    this.populateServicesData(entry, false);
    this.populateCalendarData(entry, this.selectedEntry().state, false);
    this.updateCostsSummary();
    this.checkEditingIssuer();
    this.setExternalCraneUsageSelected();
    this.setExternalCraneUsageManaged();
    this.setExternalCraneUsageAmount();
  }

  verifyEntry(entry: EntryDTO) {
    this.currentNoa.entries.find(e => e.berthNumber === entry.berthNumber)!.state = NoaState.VERIFIED;
    this.saveNoaEdits(this.currentNoa, entry.bid, false);
  }

  addEntry() {
    let numEntries = this.currentNoa.entries.length;
    let entry = structuredClone(this.currentNoa.entries[numEntries-1]);
    entry.berthNumber = this.originalNoa?.berthNumber?.trim() || '';
    entry.berthNumber += "/" + (numEntries+1);
    entry.eta = null as any;
    entry.etd = null as any;
    entry.aisArrival = null as any;
    entry.aisDeparture = null as any;

    this.rememberAuxEntryData();

    let auxData = {
      commodities: cloneProvisions(this.auxEntryData[numEntries-1].commodities),
      services: cloneProvisions(this.auxEntryData[numEntries-1].services),
      unchanged: true
    };
    this.auxEntryData.push(auxData);
    this.currentNoa.entries.push(entry);
    this.selectedEntry.set(entry);
    this.displayEntriesSidebar = false;
    this.selectedCommodities.set(auxData.commodities);
    this.selectedServices.set(auxData.services);

    this.populateShipData(this.currentNoa!.ship, entry, false);
    this.populateShipDetails(entry, false);
    this.populateServicesData(entry, false);
    this.populateCalendarData(entry, this.selectedEntry().state, false);
    this.updateCostsSummary();

    this.setExternalCraneUsageSelected();
    this.setExternalCraneUsageManaged();
    this.setExternalCraneUsageAmount();
  }

  async initAvailableCostTypes(bid: string | undefined) {
    this.allCostTypes.set(await firstValueFrom(
      // all categories, exclude disabled
      this.costTypeApiService.getCostTypes(undefined, true, bid)
    ));

    this.selectedServices.set([]);
    this.selectedCommodities.set([]);

    this.availableCommodities.set(
      this.allCostTypes()
        .filter((ct) => ct.type == CostCategory.COMMODITY_DUE && ct.tag !== CostTypeTag.ISPS_FEE)
    );
    this.availableServices.set(
      this.allCostTypes()
        .filter((ct) => ct.type == CostCategory.SERVICE)
        .map(costTypeToProvision)
    );
    this.ispsFeeByCurrency = this.allCostTypes()
      .filter((ct) => ct.tag === CostTypeTag.ISPS_FEE)
      .reduce((acc, ct) => {
        acc[ct.currency] = ct;
        return acc;
      }, {} as {[currency: string]: CostTypeDTO});
  }

  updateQuantities(provision: Provision, quantities: ProvisionQuantity[]) {
    if (provision.costType.units.length == 0) {
      provision.quantities[0] = quantities[0] ? quantities[0].quantity : 1;
      return;
    }

    provision.costType.units.forEach((unit, i) => {
      let quantity = quantities.find((q) => q.unit === unit.name);
      if (quantity) {
        provision.quantities[i] = quantity.quantity;
      }
    });
  }

  readProvisionDTOs(provisions: ProvisionDTO[]): {failures: number, commodities: Provision[], services: Provision[]} {
    let newSelectedCommodities: Provision[] = [];
    let newSelectedServices: Provision[] = [];

    let failures = 0;

    provisions.forEach((provision) => {
      let commodityDue = this.availableCommodities().find(
        (ct) => ct.bid === provision.costTypeBid
      );
      let service = this.availableServices().find(
        (p) => p.costType.bid === provision.costTypeBid
      );

      if (Object.values(this.ispsFeeByCurrency).map(isps => isps.bid).includes(provision.costTypeBid)) return;

      if (commodityDue) {
        let commodityProvision = costTypeToProvision(commodityDue);
        this.updateQuantities(commodityProvision, provision.quantities);
        commodityProvision.recipient = provision.recipient;
        commodityProvision.commodityDirection = provision.commodityDirection;
        newSelectedCommodities.push(commodityProvision);
      } else if (service) {
        // prevent different entries from using the same service object
        service = cloneProvision(service);
        this.updateQuantities(service, provision.quantities);
        service.recipient = provision.recipient;
        service.commodityDirection = provision.commodityDirection;
        newSelectedServices.push(service);
      } else {
        failures += 1;
      }
    });

    return {
      failures,
      commodities: newSelectedCommodities,
      services: newSelectedServices,
    }
  }

  initEditingNoa(noaRequest: NoaDTO, entryNumber?: number) {
    this.originalNoa = structuredClone(noaRequest);

    let numEntries = this.originalNoa.entries.length;
    if (entryNumber === undefined || entryNumber > numEntries || entryNumber <= 0) {
      entryNumber = numEntries;
    }
    this.selectedEntry.set(this.originalNoa.entries[entryNumber-1]);

    let totalFailures = 0;
    this.auxEntryData = [];
    for (let entry of this.originalNoa.entries) {
      let {failures, commodities, services} = this.readProvisionDTOs(entry.provisions);
      totalFailures += failures;
      this.auxEntryData.push({commodities, services, unchanged: true});
    }

    this.selectedCommodities.set(this.auxEntryData[entryNumber-1].commodities);
    this.selectedServices.set(this.auxEntryData[entryNumber-1].services);

    this.initOriginalForms();

    if (totalFailures > 0) {
      this.messageService.add({
        severity: 'error',
        summary: translate('noa.cantFindServices', { totalFailures }),
      });
    }
    this.updateCostsSummary();
  }

  ngOnDestroy() {
    this.subs.forEach((sub) => sub.unsubscribe());
  }

  updateCostsSummary() {
    this.invoiceDues = this.invoiceDuesService.getInvoiceDues(
      this.allCostTypes().filter(ct => ct.type === CostCategory.SHIPPING_DUE),
      this.shipData.getRawValue().eta,
      this.shipData.getRawValue().etd,
      this.shipData.getRawValue().aisArrival,
      this.shipData.getRawValue().aisDeparture,
      this.shipData.getRawValue().grossTonnage,
      this.shipData.getRawValue().length,
      this.selectedCommodities(),
      this.ispsFeeByCurrency,
      this.selectedServices(),
      this.selectedEntry().issuerFullName || this.issuerFullName || "",
      this.currentNoa.entries.length,
      this.getSummedDaysOfAllEntries(),
      this.shipData.getRawValue().shipType,
    );
  }

  private getSummedDaysOfAllEntries(): number {
    return this.currentNoa.entries.reduce((sum, entry) => {
      let period = this.shippingDuesEvaluationSerice.getShippingDuesPeriod(entry.eta, entry.etd, entry.aisArrival, entry.aisDeparture);
      if (period.from != null && period.to != null) {
        return sum + daysBetween(new Date(period.from), new Date(period.to));
      }
      return sum;
    }, 0);
  }

  @HostListener('window:beforeunload')
  canDeactivate(): boolean {
    // Don't warn if the user just clicked submit
    if (this.awaiting()) {
      return true;
    }

    let data: any = this.mergeForms().mergedNoa;
    data.state = undefined;

    // creating a new NoA - all fields have to be empty
    if (this.originalNoa == null) {
      return Object.values(data).every((v) => !v);
    }

    // editing an existing NoA - no edits made
    return !this.isEdited() && !this.currentFormInvalid();
  }

  prepareDataToSend() {
    this.rememberAuxEntryData();
    this.updateCurrentNoaAndSelectedEntry();
  }

  submit(copyState: boolean = false, confirm: boolean = false) {
    this.prepareDataToSend();

    if (copyState) {
      this.selectedEntry().state = this.originalNoa!.entries.find(entry => entry.berthNumber === this.selectedEntry().berthNumber)?.state || NoaState.SUBMITTED;
    } else if (this.authService.isPortCoordinator() && confirm) {
      this.currentNoa.entries.find(entry => entry.berthNumber === this.selectedEntry().berthNumber)!.state = NoaState.CONFIRMED;
    } else {
      this.currentNoa.entries.find(entry => entry.berthNumber === this.selectedEntry().berthNumber)!.state = NoaState.SUBMITTED;
    }

    if (this.originalNoa) {
      this.saveNoaEdits(this.currentNoa, this.selectedEntry().bid);
    } else {
      this.submitNewNoa(this.currentNoa);
    }
  }

  verify() {
    this.prepareDataToSend();
    let selectedEntryOriginal = this.originalNoa!.entries.find(entry => entry.berthNumber === this.selectedEntry().berthNumber);
    if (!selectedEntryOriginal) {
      this.messageService.add({
        severity: 'error',
        summary: translate('noaDetails.verifyError'),
      });
      return;
    }

    Object.assign(this.selectedEntry(), { state: NoaState.VERIFIED });
    this.saveNoaEdits(this.currentNoa, this.selectedEntry().bid, false);
  }

  confirm() {
    this.submit(false, true);
  }

  markAsDeparted() {
    this.confirmationService.confirm({
      header: translate('noa.markAsDepartedConfirmationHeader'),
      message: translate('noa.markAsDepartedConfirmationDetail'),
      accept: () =>
        this.changeNoaStateAndExit(NoaState.NOTICED_ABT_DEPARTURE, 'noa.markAsDepartedSuccess', 'noa.markAsDepartedError')
    });
  }

  cancelVerification() {
    this.confirmationService.confirm({
      header: translate('noa.cancelVerificationConfirmationHeader'),
      accept: () =>
        this.changeNoaStateAndExit(NoaState.NOTICED_ABT_DEPARTURE, 'noa.markAsDepartedSuccess', 'noa.markAsDepartedError', false)
    });
  }

  rejectNoa() {
    this.displayRejectionDialog = true;
  }

  cancelNoa() {
    this.confirmationService.confirm({
      header: translate('noaDetails.cancelConfirmationHeader'),
      message: translate('noaDetails.cancelConfirmationDetail'),
      accept: () =>
        this.changeNoaStateAndExit(NoaState.CANCELLED, 'noaDetails.cancelSuccess', 'noaDetails.cancelError')
    });
  }

  completeNoa() {
    this.confirmationService.confirm({
      header: translate('noaDetails.completeConfirmationHeader'),
      accept: () =>
        this.changeNoaStateAndExit(NoaState.COMPLETED, 'noaDetails.completeSuccess', 'noaDetails.completeError')
    });
  }

  private changeNoaStateAndExit(newState: NoaState, successMessageKey: string, errorMessageKey: string, exitWithMessage = true) {
    this.awaiting.set(true);
    this.selectedEntry().bid = this.originalNoa?.entries.find(entry => entry.berthNumber === this.selectedEntry().berthNumber)?.bid || null;

    this.noaApiService.changeState(this.originalNoa!.bid!, this.selectedEntry().bid!, newState).subscribe({
      next: () => {
        this.exitWithMessageIfNoEditedEntries(successMessageKey, exitWithMessage);
        this.selectedEntry().state = newState;
      },
      error: () => {
        this.awaiting.set(false);
        this.messageService.add({
          severity: 'error',
          summary: translate('error'),
          detail: translate(errorMessageKey),
        });
      },
    });
  }

  saveDraft() {
    this.prepareDataToSend();
    Object.assign(this.selectedEntry(), { state: NoaState.PRIVATE });
    if (this.originalNoa) {
      if (this.selectedEntry().state === NoaState.PRIVATE) {
        this.saveNoaEdits(this.currentNoa);
      } else {
        this.messageService.add({
          severity: 'error',
          summary: translate('noa.cantSaveDraft'),
        });
      }
    } else {
      this.submitNewNoa(this.currentNoa);
    }
  }

  private submitNewNoa(noaRequest: NoaDTO) {
    this.awaiting.set(true);
    this.noaApiService.submitNoa(noaRequest).subscribe({
      next: () =>
        this.exitWithMessageIfNoEditedEntries('noa.submitSuccess'),
      error: (err) => this.onActionError(err),
    });
  }

  private saveNoaEdits(noaRequest: NoaDTO, entryBid: string | null = this.selectedEntry().bid, exitWithMessage = true) {
    this.awaiting.set(true);
    this.noaApiService.editNoa(noaRequest, entryBid).subscribe({
      next: () =>
        this.exitWithMessageIfNoEditedEntries('noa.submitSuccess', exitWithMessage),
      error: (err) => this.onActionError(err),
    });
  }

  private onActionError(err: any) {
    let summary =
      err.error?.message == 'Vessel restricted'
        ? translate('noa.vesselRestrictedError', {email: this.portContactEmail})
        : translate('noa.submitError');

    this.messageService.add({ severity: 'error', summary });
    this.awaiting.set(false);
  }

  private mergeForms(overrideEntriesFromOriginal: boolean = false, entryToSelectAfterOverride?: number): {mergedNoa: NoaDTO, selectedEntry: EntryDTO} {
    let purposeOfCallControl = this.shipDetails.get('purposeOfCall')!;
    let purposeEnum = purposeOfCallToEnum(purposeOfCallControl.value);
    let purpose: string = purposeEnum ? purposeEnum as string : purposeOfCallControl.value;
    
    let shipData = this.shipData.getRawValue();
    let shipDetails = this.shipDetails.getRawValue();
    let servicesData = this.servicesData.getRawValue();
    let calendarData = this.calendarData.getRawValue();

    let mergedEntry: EntryDTO = {
      noaBid: null,
      bid: null,
      eta: shipData.eta,
      etd: shipData.etd,
      state: calendarData.state,
      aisArrival: shipData.aisArrival,
      aisDeparture: shipData.aisDeparture,
      maxDraftArrival: shipData.maxDraftArrival,
      maxDraftDeparture: shipData.maxDraftDeparture,
      completed: false,
      berthNumber: null,
      nextPort: shipData.nextPort,
      lastPort: shipDetails.lastPort,
      purpose: purpose,
      cargoOperations: servicesData.cargoOperations,
      cargoOperationsNotes: servicesData.cargoOperationsNotes,
      remarks: servicesData.remarks,
      quayBid: calendarData.quayBid,
      bollardFrom: calendarData.bollardFrom,
      bollardTo: calendarData.bollardTo,
      provisions: [],
      issuer: null,
      issuerFullName: null,
      companyId: null,
    };
    let mergedShip: ShipDTO = {
      imo: shipData.imo,
      name: shipData.vesselName,
      owner: shipData.ownerName,
      shipType: shipData.shipType,
      shipTypeOther: shipData.shipType === ShipType.OTHER ? shipData.shipTypeOther : null,
      nationalityCode: shipData.nationalityCode,
      callSign: shipData.callSign,
      netTonnage: shipData.netTonnage,
      grossTonnage: shipData.grossTonnage,
      deadweight: shipData.deadweight,
      length: shipData.length,
    };

    let mergedNoa: NoaDTO = {
        bid: this.originalNoa?.bid,
        berthNumber: null,
        entries: [],
        ship: mergedShip,
        multipleEntry: this.multipleEntry,
        companyName: this.originalNoa?.companyName || null,
    };

    if ((!this.currentNoa || overrideEntriesFromOriginal) && this.originalNoa) {
      let entries = this.originalNoa.entries;
      mergedNoa.entries = [...entries];

      let numEntries = mergedNoa.entries.length;
      if (entryToSelectAfterOverride === undefined || entryToSelectAfterOverride > numEntries || entryToSelectAfterOverride <= 0) {
        entryToSelectAfterOverride = numEntries;
      }

      return {mergedNoa, selectedEntry: entries[entryToSelectAfterOverride - 1]};
    }

    if (!this.currentNoa && !this.originalNoa) {
      mergedNoa.entries.push(mergedEntry);
      mergedEntry.berthNumber = "/" + (mergedNoa.entries.length);
      return {mergedNoa, selectedEntry: mergedEntry};
    }

    let selectedEntryIndex = this.getSelectedEntryIndex();
    if (selectedEntryIndex === -1) {
      mergedNoa.entries.push(mergedEntry);
      mergedEntry.berthNumber = (this.originalNoa?.berthNumber || "") + "/" + (mergedNoa.entries.length);
      return {mergedNoa, selectedEntry: mergedEntry};
    }
    else {
      mergedEntry.berthNumber =
          this.currentNoa.entries[selectedEntryIndex].berthNumber
          || ((this.originalNoa?.berthNumber || "") + "/" + (selectedEntryIndex + 1));
      mergedNoa.entries = [...this.currentNoa.entries];
      mergedNoa.entries[selectedEntryIndex] = mergedEntry;
      return {mergedNoa, selectedEntry: mergedEntry};
    }
  }

  updateCurrentNoaAndSelectedEntry(overrideEntriesFromOriginal: boolean = false, entryToSelectAfterOverride?: number) {
    let {mergedNoa, selectedEntry} = this.mergeForms(overrideEntriesFromOriginal, entryToSelectAfterOverride);

    if (!overrideEntriesFromOriginal) {
      for (let i = this.auxEntryData.length; i < mergedNoa.entries.length; i++) {
        this.auxEntryData.push({commodities: [], services: [], unchanged: true});
      }
    }
    this.copyAuxiliaryEntryData(selectedEntry);
    this.currentNoa = mergedNoa;
    this.copyProvisionsToEntries();
    this.selectedEntry.set(selectedEntry);
    this.auxEntryData[this.getSelectedEntryIndex()].unchanged = !this.formattedDifferences.hasOwnProperty(this.selectedEntry().berthNumber!);
  }

  getSelectedEntryIndex() {
    return this.currentNoa.entries.findIndex((e) => e.berthNumber === this.selectedEntry().berthNumber);
  }

  private copyAuxiliaryEntryData(selectedEntry: EntryDTO) {
    selectedEntry.bid = this.originalNoa?.entries.find(entry => entry.berthNumber === selectedEntry.berthNumber)?.bid || null;
    selectedEntry.rejectionComment = this.originalNoa?.entries.find(entry => entry.berthNumber === selectedEntry.berthNumber)?.rejectionComment || undefined;
    selectedEntry.issuerFullName = this.originalNoa?.entries.find(entry => entry.berthNumber === selectedEntry.berthNumber)?.issuerFullName || this.issuerFullName || '';
    selectedEntry.issuer = this.originalNoa?.entries.find(entry => entry.berthNumber === selectedEntry.berthNumber)?.issuer || "";
    selectedEntry.companyId = this.originalNoa?.entries.find(entry => entry.berthNumber === selectedEntry.berthNumber)?.companyId  || null;
  }

  copyProvisionsToEntries() {
    for (let i = 0; i < Math.min(this.currentNoa.entries.length, this.auxEntryData.length); i++) {
      this.currentNoa.entries[i].provisions = this.getProvisionRequests([...this.auxEntryData[i].commodities, ...this.auxEntryData[i].services]);
    }
  }

  getProvisionRequests(provisions: Provision[]) {
    let provisionRequests: ProvisionDTO[] = provisions.map((provision) => ({
      costTypeBid: provision.costType.bid,
      quantities: provision.quantities.map((quantity, i) => ({
        quantity: quantity,
        unit: provision.costType.units[i]?.name ?? null,
      })),
      recipient: provision.recipient,
      commodityDirection: provision.commodityDirection,
    }));

    return provisionRequests;
  }

  isPortCoordinator() {
    return this.authService.isPortCoordinator();
  }

  isEdited(): boolean {
    const berthNumber = this.selectedEntry().berthNumber;
    const hasNoaDiff = this.formattedDifferences.hasOwnProperty('_noa');
    // Changing multipleEntry is not considered an edit
    const onlyMultipleEntry =
        hasNoaDiff &&
        Object.keys(this.formattedDifferences['_noa']).length === 1 &&
        Object.keys(this.formattedDifferences['_noa'])[0] === 'multipleEntry';

    return (
        (hasNoaDiff && !onlyMultipleEntry) ||
        (berthNumber !== null && this.formattedDifferences.hasOwnProperty(berthNumber))
    );
  }

  setupDiffWatcher(observable: Observable<any>, originalNoa: () => NoaDTO | null, updateDiff: (diff: any) => void) {
    observable
      .pipe(debounceTime(300))
      .subscribe(() => {
        const original = originalNoa();
        this.updateCurrentNoaAndSelectedEntry();

        if (original) {
          let differences = this.noaDifferenceService.getFormattedDifferences(original!, this.currentNoa, this.allCostTypes());
          updateDiff(differences);
        }
      });
  }

  private setupExternalCraneUsageManagement() {
    let cargoOperationsSub = this.servicesData.get('cargoOperations')?.valueChanges.subscribe((value) => {
      this.setExternalCraneUsageSelected();
      this.setExternalCraneUsageManaged();
      this.setExternalCraneUsageAmount();
    });

    let amountsSub = this.$selectedCommodities.subscribe(() => this.setExternalCraneUsageAmount());

    if (cargoOperationsSub) {
      this.subs.push(cargoOperationsSub);
    }
    if (amountsSub) {
      this.subs.push(amountsSub);
    }
  }

  private isManaged(tag: CostTypeTag): boolean {
    return this.automaticallyManagedServiceTags().includes(tag);
  }

  private setExternalCraneUsageAmount() {
    if (!this.isManaged(CostTypeTag.EXTERNAL_CRANE_USAGE)) return;

    let craneService = 
      this.selectedServices().find((service) => service.costType.tag === CostTypeTag.EXTERNAL_CRANE_USAGE) || 
      this.availableServices().find((service) => service.costType.tag === CostTypeTag.EXTERNAL_CRANE_USAGE);
  
    if (craneService) {
      let totalAmount = this.selectedCommodities().reduce((sum, commodity) => sum + commodity.quantities.reduce((a, b) => a + b, 0), 0);
      craneService.quantities[0] = totalAmount;
    }
  }

  private setExternalCraneUsageManaged() {
    let value = this.servicesData.get('cargoOperations')?.value;

    if (value === CargoOperations.SHORE_CRANE && !this.isManaged(CostTypeTag.EXTERNAL_CRANE_USAGE)) {
      this.automaticallyManagedServiceTags.update((tags) => [...tags, CostTypeTag.EXTERNAL_CRANE_USAGE]);
    }
    else if (value !== CargoOperations.SHORE_CRANE) {
      this.automaticallyManagedServiceTags.update((tags) => tags.filter(tag => tag !== CostTypeTag.EXTERNAL_CRANE_USAGE));
    }
  }

  private setExternalCraneUsageSelected() {
    let value = this.servicesData.get('cargoOperations')?.value;
    let existingCraneService = this.selectedServices().find(
      (service) => service.costType.tag === CostTypeTag.EXTERNAL_CRANE_USAGE
    );

    if (value === CargoOperations.SHORE_CRANE && !existingCraneService) {
      // Add external crane usage
      let craneService = this.availableServices().find(
        (service) => service.costType.tag === CostTypeTag.EXTERNAL_CRANE_USAGE
      );
      if (craneService) {
        this.selectedServices.update((services) => [...services, craneService]);

        if (this.currentStep == 2) {
          // Show message only if the user is on the services step (prevent showing the message on page load)
          this.messageService.add({
            severity: 'warn',
            summary: translate('noa.addedCraneService'),
          });
        }
      }
    }
    else if (value !== CargoOperations.SHORE_CRANE && existingCraneService && this.isManaged(CostTypeTag.EXTERNAL_CRANE_USAGE)) {
      // Remove external crane usage if it exists
      this.selectedServices.update((services) =>
        services.filter(
          (service) => service.costType.tag !== CostTypeTag.EXTERNAL_CRANE_USAGE
        )
      );
    }
  }

  updateHistoricalDifferences() {
    if (this.previousVersions === undefined || this.previousVersions === null || this.originalNoa === null) {
      return;
    }
    this.formattedHistoricalDifferences = this.noaDifferenceService.getFormattedDifferences(
      this.previousVersions,
      this.originalNoa,
      this.allCostTypes()
    );
  }

  hasAnyHistoricalDifferences(): boolean {
    let diffCount = Object.keys(this.formattedHistoricalDifferences).length;
    let comment = this.selectedEntry().rejectionComment;
    return (diffCount > 0 || !!comment);
  }

  submitNoaRejection() {
    this.prepareDataToSend();
    this.selectedEntry().rejectionComment = this.comment;
    this.selectedEntry().state = NoaState.REJECTED;
    this.currentNoa.bid = this.originalNoa!.bid;
    this.awaiting.set(true);
    this.noaApiService.rejectNoa(this.currentNoa, this.selectedEntry().bid!).subscribe({
      next: () =>
        this.exitWithMessageIfNoEditedEntries('noa.noaRejectionSuccess'),
      error: () => {
        this.messageService.add({
          severity: 'error',
          summary: translate('noa.noaRejectionError'),
        });
        this.awaiting.set(false);
      },
    });
  }

  exitWithMessage(message: string, severity: string) {
    this.router.navigate(['/arrivals'], {
      state: { toast: { message, severity } },
    });
  }

  @HostListener('window:keydown', ['$event'])
  private fastFormCompletion(event: KeyboardEvent) {
    if (environment.production || !(event.target instanceof HTMLBodyElement)) {
      return;
    }

    if (event.key === ';') {
      this.shipData.patchValue(SHIP_FORM_MOCK);
      this.shipDetails.patchValue(SHIP_DETAILS_FORM_MOCK);
      this.servicesData.patchValue(SERVICES_FORM_MOCK);
      this.updateCostsSummary();
    }
    if (event.key === '.') {
      console.log(this.currentNoa);
      console.log(this.auxEntryData);
    }
  }

  static validateStep(value: number, stepSize: number | null) {
    if (stepSize == null) return value;
    const precision = Math.round(1 / stepSize);
    const rounded = Math.round(value * precision) / precision;
    if (Math.abs(value - rounded) > Number.EPSILON) {
      return rounded
    }
    return value
  }

  protected readonly Object = Object;
  protected readonly NoaState = NoaState;
}
