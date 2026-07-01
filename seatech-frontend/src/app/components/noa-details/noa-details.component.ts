import { ChangeDetectorRef, Component, computed, effect, inject, input, OnDestroy, output, signal, WritableSignal } from '@angular/core';
import {EntryDTO, NoaDTO} from '../noa/models/form-models';
import { ReactiveFormsModule } from '@angular/forms';
import { DatePipe, NgClass, NgForOf, NgIf } from '@angular/common';
import { ButtonDirective } from 'primeng/button';
import { CalendarModule } from 'primeng/calendar';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { TooltipModule } from 'primeng/tooltip';
import { TabViewModule } from 'primeng/tabview';
import {
  mapCostTypeToProvisionWithQuantities,
  Provision,
} from '../../models/provision.model';
import {CostCategory, CostTypeDTO, UnitDTO} from '../../models/cost-type.model';
import { CostTypeApiService } from '../../services/cost-type-api.service';
import { firstValueFrom, Subscription } from 'rxjs';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ToastModule } from 'primeng/toast';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import {
  TranslocoDirective,
  TranslocoPipe,
  TranslocoService,
} from '@jsverse/transloco';
import { getTimezoneOffset } from '../../utils/date-utils';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import {InvoiceDialogEntryComponent} from '../noa/invoice-dialogs/invoice-dialog-entry/invoice-dialog-entry.component';
import { ALL_PURPOSE_OPTIONS } from '../noa/models/purpose-of-call';
import { InvoiceDialogNoaComponent } from "../noa/invoice-dialogs/invoice-dialog-noa/invoice-dialog-noa.component";

@Component({
  selector: 'app-noa-details',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    DatePipe,
    NgIf,
    ButtonDirective,
    CalendarModule,
    InputTextModule,
    InputNumberModule,
    NgClass,
    TooltipModule,
    TabViewModule,
    NgForOf,
    ToastModule,
    ConfirmDialogModule,
    TranslocoDirective,
    TranslocoPipe,
    ProgressSpinnerModule,
    InvoiceDialogEntryComponent,
    InvoiceDialogNoaComponent
],
  providers: [ConfirmationService],
  templateUrl: './noa-details.component.html',
  styleUrl: './noa-details.component.scss',
})
export class NoaDetailsComponent implements OnDestroy {
  private costTypeApiService = inject(CostTypeApiService);
  private changeDetectorRef = inject(ChangeDetectorRef);
  private translocoService = inject(TranslocoService);

  noa = input.required<NoaDTO>();
  entry = input<EntryDTO | null>(null);
  twoColumnLayout = input<boolean>(false);
  readonly = input<boolean>(false);
  preview = input<boolean>(false);
  onEditNoA = output<void>();


  selectedProvisions: WritableSignal<Provision[]> = signal([]);
  openTab = 0;
  costTypes: CostTypeDTO[] = [];

  selectedEntry = computed(() => this.entry() || (this.noa().entries.length == 1 ? this.noa().entries[0] : null));
  selectedServices = computed(() => this.selectedProvisions().filter((p) => p.costType.type === CostCategory.SERVICE));
  selectedCommodityDues = computed(() => this.selectedProvisions().filter((p) => p.costType.type === CostCategory.COMMODITY_DUE));

  subscription: Subscription | undefined;
  rendered: boolean = false;
  displayInvoiceDialog = false;

  protected getTimezoneOffset = getTimezoneOffset;

  constructor() {
    effect(() => {
      this.rendered = false;

      this.initProvisionsFromDTO()
        .then(() => this.rendered = true);

      if (this.selectedProvisions.length == 0) {
        this.openTab = 0;
      }

      this.changeDetectorRef.detectChanges();
    }, {
      // It's safe to allow signal writes, because this effect will be triggered by this.noa and this.entry, and will write
      // only to this.selectedProvisions which has two computed signals that depend on it and won't cause an infinite loop.
      allowSignalWrites: true,
    });

    this.subscription = this.translocoService.langChanges$.subscribe(this.updateCostTypesTranslations.bind(this));
  }

  ngOnDestroy() {
    this.subscription?.unsubscribe();
  }

  async initProvisionsFromDTO() {
    let selectedEntry = this.selectedEntry();

    if (!selectedEntry) {
      this.selectedProvisions.set([]);
      return;
    }

    this.costTypes = await firstValueFrom(
      this.costTypeApiService.getCostTypes(undefined, true, this.noa()?.bid)
    );
    this.selectedProvisions.set(mapCostTypeToProvisionWithQuantities(
      this.costTypes,
      selectedEntry.provisions
    ));
  }

  updateCostTypesTranslations() {
    let costTypes: CostTypeDTO[] = this.selectedProvisions().map(p => p.costType);
    this.costTypeApiService.updateTranslations(costTypes).subscribe();
  }

  getPurposeOfCallText(purpose: string) {
    if (ALL_PURPOSE_OPTIONS.includes(purpose as any)) {
      return this.translocoService.translate(`noa.shipDetails.purposeOptions.${purpose}`);
    }
    return purpose;
  }

  changeTab(event: any) {
    // Workaround for the issue with tabView appending content instead of replacing it when used inside p-stepper component
    this.openTab = event.index;
    this.changeDetectorRef.detectChanges();
  }

  async showInvoiceDialog() {
    if (this.costTypes.length === 0) {
      this.costTypes = await firstValueFrom(this.costTypeApiService.getCostTypes(undefined, true, this.noa()?.bid));
    }
    this.displayInvoiceDialog = true;
  }

  getUnitName(units: UnitDTO[], index: number): string {
    return units[index]?.name ?? '';
  }
}
