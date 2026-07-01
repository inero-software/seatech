import { Component, inject, input, OnDestroy, OnInit, output } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { ReactiveFormsModule, FormGroup, Validators } from '@angular/forms';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { CommonModule } from '@angular/common';
import { MessageService } from 'primeng/api';
import { NoaApiService } from '../../../services/noa-api.service';
import { Calendar, CalendarModule } from 'primeng/calendar';
import { ShipForm } from '../models/form-models';
import { debounceTime, Subject, Subscription } from 'rxjs';
import { translate, TranslocoDirective, TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { TooltipModule } from 'primeng/tooltip';
import { Store } from '@ngrx/store';
import { selectDefaultEtd, selectPortContactEmail } from '../../../store/serverConfig/serverConfig.reducer';
import {UnitDTO} from '../../../models/cost-type.model';
import {CostTypeApiService} from '../../../services/cost-type-api.service';
import {NoaComponent} from '../noa.component';
import { DropdownModule } from 'primeng/dropdown';
import { SplitButtonModule } from 'primeng/splitbutton';
import { selectShipType } from '../../../store/enums/enum.reducer';
import { DefaultEtdSettings } from '../../../models/constants.model';
import { AutoCompleteModule } from 'primeng/autocomplete';
import { environment } from '../../../../environments/environment';
import { InputGroupModule } from 'primeng/inputgroup';
import { OverlayPanelModule } from 'primeng/overlaypanel';

@Component({
  selector: 'app-ship-data',
  standalone: true,
  imports: [
    ButtonModule,
    ReactiveFormsModule,
    InputTextModule,
    InputNumberModule,
    CommonModule,
    CalendarModule,
    TranslocoDirective,
    TooltipModule,
    TranslocoPipe,
    DropdownModule,
    SplitButtonModule,
    AutoCompleteModule,
    InputGroupModule,
    OverlayPanelModule
  ],
  templateUrl: './ship-data.component.html',
  styleUrl: './ship-data.component.scss',
})
export class ShipDataComponent implements OnInit, OnDestroy {
  apiService = inject(NoaApiService);
  messageService = inject(MessageService);
  store = inject(Store);
  costTypeApiService = inject(CostTypeApiService);
  translocoService = inject(TranslocoService);

  recalculateCostsSummary = output();

  portContactEmail: string = ''

  form = input.required<FormGroup>();
  showAisTimes = input.required<boolean>();
  showAisTooltips = input.required<boolean>();
  readonly = input<boolean>(false);
  formattedHistoricalDifferences = input.required<{ [berthNumber: string]: { [key: string]: { original: any; edited: any } } }>();
  isDraft = input<boolean>(false);
  allAisDepartureSuggestions = input.required<Date[]>();

  shipTypeOptions: string[] = [];
  defaultEtd: DefaultEtdSettings | null = null;
  nextPortSuggestions: { portCode: string; countryCode: string; portName: string }[] = [];
  readonly enablePortCountryCode = environment.enablePortCountryCode;

  units: UnitDTO[] = [];
  loading = false;
  lastImoChecked = '';
  importChangedFields = new Set<string>();
  importButtonOptions = [{label: 'Import from AIS', command: () => this.importData(true)}];
  editsAffectingCosts = new Subject<void>();
  subscriptions: Subscription[] = [];

  constructor() {
    this.subscriptions.push(
      this.editsAffectingCosts
        .pipe(debounceTime(500))
        .subscribe(() => this.recalculateCostsSummary.emit())
    );
  }

  ngOnInit() {
    this.store.select(selectPortContactEmail).subscribe((email) => this.portContactEmail = email);
    this.store.select(selectShipType).subscribe((types) => this.shipTypeOptions = types);
    this.store.select(selectDefaultEtd).subscribe((defaultEtd) => this.defaultEtd = defaultEtd);
    this.costTypeApiService.getUnits().subscribe(units => this.units = units);
    this.subscriptions.push(
      this.translocoService.selectTranslate('noa.shipData.directImport').subscribe((translated) => {
        this.importButtonOptions = [{label: translated, command: () => this.importData(true)}];
      })
    );
  }

  ngOnDestroy() {
    this.subscriptions.forEach(subscription => subscription.unsubscribe());
  }

  aisDepartureSuggestions(): Date[] {
    if (!this.fc['aisArrival'].value) {
      return this.allAisDepartureSuggestions();
    }
    
    const aisArrival: Date = new Date(this.fc['aisArrival'].value);
    return this.allAisDepartureSuggestions().filter(date => date > aisArrival);
  }

  hasDifference(fieldName: string): boolean {
    return this.formattedHistoricalDifferences().hasOwnProperty(fieldName);
  }

  wasChangedByImport(fieldName: string): boolean {
    return this.importChangedFields.has(fieldName);
  }

  get fc() {
    return this.form().controls;
  }

  get importDisabled() {
    return (
      this.fc['imo'].invalid ||
      this.loading ||
      this.readonly() && !this.isDraft() ||
      this.apiService.normalizeImo(this.fc['imo'].value) === this.lastImoChecked
    );
  }

  importData(vesselfinderOnly: boolean) {
    let imo = this.form().value.imo;
    imo = this.apiService.normalizeImo(imo);

    if (imo === this.lastImoChecked) {
      return;
    }

    this.loading = true;
    this.lastImoChecked = imo;

    this.apiService.getShipDataCompletion(imo, vesselfinderOnly).subscribe({
      next: (data: ShipForm) => {
        this.loading = false;
        if (data === null) {
          this.showNotFoundToast(imo);
        } else {
          this.importChangedFields.clear();
          const dateFields = new Set(['eta', 'etd', 'aisArrival', 'aisDeparture']);
          const patchData: Partial<Record<string, any>> = {};

          for (const key of Object.keys(data) as (keyof ShipForm)[]) {
            const value = data[key];
            if (value === null || value === undefined || value === '') {
              continue;
            }
            this.importChangedFields.add(key);
            if (dateFields.has(key)) {
              patchData[key] = new Date(value as any);
            } else {
              patchData[key] = value;
            }
          }

          this.form().patchValue(patchData, { emitEvent: false });

          for (const key of this.importChangedFields) {
            const control = this.form().get(key);
            if (control) {
              const sub = control.valueChanges.subscribe(() => {
                this.importChangedFields.delete(key);
                sub.unsubscribe();
              });
              this.subscriptions.push(sub);
            }
          }
        }
      },
      error: (error) => {
        this.loading = false;
        var isBlacklisted = error.status === 400;
        isBlacklisted ? this.showImoBlacklistedToast(imo) : this.showNotFoundToast(imo);
      },
    });
  }

  private showNotFoundToast(imo: string) {
    this.messageService.add({
      severity: 'info',
      summary: translate('noa.shipData.imoNotFoundSummary', { imo }),
      detail: translate('noa.shipData.imoNotFoundDetail'),
    });
  }

  private showImoBlacklistedToast(imo: string) {
    this.messageService.add({
      severity: 'info',
      summary: translate('noa.shipData.imoBlacklistedSummary', { imo }),
      detail: translate('noa.shipData.imoBlacklistedDetail', {email: this.portContactEmail}),
    });
  }

  get estimatedDateFieldsTouched(): boolean {
    return (
      this.fc['eta'].dirty &&
      this.fc['etd'].dirty &&
      this.fc['eta'].touched &&
      this.fc['etd'].touched
    );
  }

  get aisDateFieldsTouched(): boolean {
    return (
      this.fc['aisArrival'].dirty &&
      this.fc['aisDeparture'].dirty &&
      this.fc['aisArrival'].touched &&
      this.fc['aisDeparture'].touched
    );
  }

  starIfRequired(fieldName: string): string {
    return this.fc[fieldName].hasValidator(Validators.required) ? '*' : '';
  }

  onEtaChanged() {
    if (this.defaultEtd != null) {
      const etaDate: Date | null = this.fc['eta'].value;

      const shouldSetEtd = !!etaDate && this.fc['etd'].untouched;
      if (shouldSetEtd) {
        const etdDate = new Date(etaDate);
        etdDate.setDate(etdDate.getDate() + this.defaultEtd.plusDays);

        const etaHour = etaDate.getHours();
        const etaMinute = etaDate.getMinutes();
        const configHour = this.defaultEtd.hour;
        const configMinute = this.defaultEtd.minute;

        if (this.defaultEtd.timeRelative) {
          etdDate.setHours(etaHour + configHour, etaMinute + configMinute, 0, 0);
        }
        else {
          etdDate.setHours(configHour, configMinute, 0, 0);
        }

        this.fc['etd'].setValue(etdDate);
      }
    }

    this.recalculateCosts();
  }

  recalculateCosts() {
    this.editsAffectingCosts.next();
  }

  setCalendarMonth(calendar: Calendar, fieldToCopy: string) {
    const date = this.fc[fieldToCopy].value;
    if (!date || !date.getMonth || !date.getFullYear) return;

    calendar.currentMonth = date.getMonth();
    calendar.currentYear = date.getFullYear();
    calendar.createMonths(calendar.currentMonth, calendar.currentYear);
  }

  getUnitData(unitName: string) {
    return this.units.find(costType => costType.name === unitName) || {
      decimalPlaces: 0,
      name: unitName,
      stepSize: 0
    };
  }

  protected readonly Array = Array;
  protected readonly NoaComponent = NoaComponent;

  searchNextPortSuggestions(event: { query: string }) {
    const query = event.query;
    if (!query || query.length < 3) {
      this.nextPortSuggestions = [];
      return;
    }
    this.apiService.searchPortCodes(query).subscribe({
      next: (codes) =>  this.nextPortSuggestions = codes,
      error: () => this.nextPortSuggestions = [],
    });
  }

  onNextPortSelect(event: { value: { portCode: string; countryCode: string; portName: string } }) {
    this.fc['nextPort'].setValue(event.value.portName, { emitEvent: false });
    this.fc['nextPortCode'].setValue(event.value.portCode?.toUpperCase() ?? '');
    this.fc['nextPortCountryCode'].setValue(event.value.countryCode?.toUpperCase() ?? '');
  }

  applyAisDepartureSuggestion(date: Date) {
    if (this.fc['aisDeparture'].disabled) {
      return;
    }
    this.fc['aisDeparture'].setValue(date);
    this.recalculateCosts();
  }
}
