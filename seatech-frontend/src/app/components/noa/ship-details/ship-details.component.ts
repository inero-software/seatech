import { CommonModule } from '@angular/common';
import { Component, inject, input, OnDestroy, OnInit, output } from '@angular/core';
import { FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { CalendarModule } from 'primeng/calendar';
import { DropdownModule } from 'primeng/dropdown';
import { AutoCompleteCompleteEvent, AutoCompleteModule } from 'primeng/autocomplete';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CommodityDirection, costTypeToProvision, Provision } from '../../../models/provision.model';
import { Subscription } from 'rxjs';
import { TableModule } from 'primeng/table';
import { CostTypeDTO } from '../../../models/cost-type.model';
import { SelectButtonModule } from 'primeng/selectbutton';
import { allPurposeOptionsTranslations, PURPOSE_TRANSLATION_KEYS, PurposeOptions, updatePurposeOfCallTranslations } from '../models/purpose-of-call';
import {NoaComponent} from '../noa.component';

@Component({
  selector: 'app-ship-details',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule, InputTextModule, InputNumberModule, CalendarModule, DropdownModule, AutoCompleteModule, TranslocoDirective, TableModule, FormsModule, SelectButtonModule],
  templateUrl: './ship-details.component.html',
  styleUrl: './ship-details.component.scss'
})
export class ShipDetailsComponent implements OnInit, OnDestroy {
  translocoService = inject(TranslocoService);

  awaiting = input.required<boolean>();
  readonly = input<boolean>(false);
  readonlyOverrideCargoAmount = input.required<boolean>();
  form = input.required<FormGroup>();
  formattedHistoricalDifferences = input.required<{ [berthNumber: string]: { [key: string]: { original: any; edited: any } } }>();

  filteredPurposeOptions: string[] = [];
  recipientSuggestions: string[] = [];
  commodityDirectionOptions = [CommodityDirection.LOADING, CommodityDirection.DISCHARGING];

  availableCommodities = input.required<CostTypeDTO[]>();
  selectedCommodities = input.required<Provision[]>();
  selectedCommoditiesChange = output<Provision[]>();

  subs: Subscription[] = [];

  get fc() {
    return this.form().controls;
  }

  ngOnInit() {
    let sub = this.translocoService
        .selectTranslate(PURPOSE_TRANSLATION_KEYS)
        .subscribe((translations: string[]) => updatePurposeOfCallTranslations(translations, this.fc['purposeOfCall']));
    this.subs.push(sub);
  }

  ngOnDestroy() {
    this.subs.forEach(sub => sub.unsubscribe());
  }

  hasDifference(fieldName: string): boolean {
    return this.formattedHistoricalDifferences().hasOwnProperty(fieldName);
  }

  updatePurposeOptions(event: AutoCompleteCompleteEvent) {
    this.filteredPurposeOptions = allPurposeOptionsTranslations
      .map(option => option.label)
      .filter(label => label.toLowerCase().includes(event.query.toLowerCase()));
  }

  addCommodity() {
    let newCommodities = [...this.selectedCommodities()];
    let provision = costTypeToProvision(this.availableCommodities()[0]);
    provision.commodityDirection = this.enforcedCommodityDirection() || CommodityDirection.LOADING;
    provision.recipient = '';
    newCommodities.push(provision);
    this.selectedCommoditiesChange.emit(newCommodities);
    this.form().updateValueAndValidity();
  }

  removeCommodity(index: number) {
    let newCommodities = [...this.selectedCommodities()];
    newCommodities.splice(index, 1);
    this.selectedCommoditiesChange.emit(newCommodities);
    this.form().updateValueAndValidity();
  }

  change() {
    this.selectedCommoditiesChange.emit([...this.selectedCommodities()]);
  }

  suggestRecipients(event: AutoCompleteCompleteEvent) {
    let allRecipients = this.selectedCommodities().map(c => c.recipient).filter(r => r) as string[];
    let filteredSuggestions = allRecipients.filter(r => r.toLowerCase().includes(event.query.toLowerCase()));
    let uniqueSuggestions = [...new Set(filteredSuggestions)];
    this.recipientSuggestions = uniqueSuggestions.sort((a, b) => a.localeCompare(b));
  }

  enforcedCommodityDirection(): CommodityDirection | null {
    let purposeValue = this.fc['purposeOfCall'].value;
    let selected = allPurposeOptionsTranslations.find(option => option.label === purposeValue);

    switch (selected?.value) {
      case PurposeOptions.LOADING:
        return CommodityDirection.LOADING;
      case PurposeOptions.DISCHARGING:
        return CommodityDirection.DISCHARGING;
      default:
        return null;
    }
  }

  setAllCommodityDirections() {
    let enforced = this.enforcedCommodityDirection();
    if (!enforced) return;

    let newCommodities = this.selectedCommodities().map(c => {
      return {
        ...c,
        commodityDirection: enforced
      };
    });
    this.selectedCommoditiesChange.emit(newCommodities);
  }

  protected readonly Array = Array;
  protected readonly CommodityDirection = CommodityDirection;
  protected readonly NoaComponent = NoaComponent;
}
