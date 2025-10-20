import { Component, inject, input, OnDestroy, OnInit, output } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { ReactiveFormsModule, FormGroup } from '@angular/forms';
import { InputTextModule } from 'primeng/inputtext';
import { InputNumberModule } from 'primeng/inputnumber';
import { CommonModule } from '@angular/common';
import { MessageService } from 'primeng/api';
import { NoaApiService } from '../../../services/noa-api.service';
import { Calendar, CalendarModule } from 'primeng/calendar';
import { ALL_SHIP_TYPES, ShipForm } from '../models/form-models';
import { debounceTime, Subject, Subscription } from 'rxjs';
import { translate, TranslocoDirective, TranslocoPipe } from '@jsverse/transloco';
import { TooltipModule } from 'primeng/tooltip';
import { Store } from '@ngrx/store';
import { selectPortContactEmail } from '../../../store/info/info.reducer';
import {UnitDTO} from '../../../models/cost-type.model';
import {CostTypeApiService} from '../../../services/cost-type-api.service';
import {NoaComponent} from '../noa.component';
import { DropdownModule } from 'primeng/dropdown';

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
    DropdownModule
  ],
  templateUrl: './ship-data.component.html',
  styleUrl: './ship-data.component.scss',
})
export class ShipDataComponent implements OnInit, OnDestroy {
  apiService = inject(NoaApiService);
  messageService = inject(MessageService);
  store = inject(Store);
  costTypeApiService = inject(CostTypeApiService);

  recalculateCostsSummary = output();

  portContactEmail: string = ''

  form = input.required<FormGroup>();
  showAisTimes = input.required<boolean>();
  showAisTooltips = input.required<boolean>();
  readonly = input<boolean>(false);
  formattedHistoricalDifferences = input.required<{ [berthNumber: string]: { [key: string]: { original: any; edited: any } } }>();
  isDraft = input<boolean>(false);

  shipTypeOptions = ALL_SHIP_TYPES;

  units: UnitDTO[] = [];
  loading = false;
  lastImoChecked = '';
  editsAffectingCosts = new Subject<void>();
  subscription: Subscription;

  constructor() {
    this.subscription = this.editsAffectingCosts
      .pipe(debounceTime(500))
      .subscribe(() => this.recalculateCostsSummary.emit());
  }

  ngOnInit() {
    this.store.select(selectPortContactEmail).subscribe((email) => this.portContactEmail = email);
    this.costTypeApiService.getUnits().subscribe(units => this.units = units);
  }

  ngOnDestroy() {
    this.subscription.unsubscribe();
  }

  hasDifference(fieldName: string): boolean {
    return this.formattedHistoricalDifferences().hasOwnProperty(fieldName);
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

  importData() {
    let imo = this.form().value.imo;
    imo = this.apiService.normalizeImo(imo);

    if (imo === this.lastImoChecked) {
      return;
    }

    this.loading = true;
    this.lastImoChecked = imo;

    this.apiService.getShipDataCompletion(imo).subscribe({
      next: (data: ShipForm) => {
        this.loading = false;
        if (data === null) {
          this.showNotFoundToast(imo);
        } else {
          this.form().patchValue(data);
          if (data.eta) {
            this.form().patchValue({ eta: new Date(data.eta) });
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
}
