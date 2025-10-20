import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, inject, input, OnInit, output, Signal } from '@angular/core';
import { FormGroup, FormsModule } from '@angular/forms';
import { InputNumberModule } from 'primeng/inputnumber';
import { ListboxModule } from 'primeng/listbox';
import { TooltipModule } from 'primeng/tooltip';
import { cloneProvisions, Provision } from '../../../models/provision.model';
import { debounceTime, Subject, Subscription } from 'rxjs';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CostTypeDTO, CostTypeTag, IntervalsNoaField } from '../../../models/cost-type.model';
import {NoaComponent} from '../noa.component';
import { PriceCalculationService } from '../../../services/pricecalc/price-calculation.service';

@Component({
  selector: 'app-cost-picker',
  standalone: true,
  imports: [InputNumberModule, FormsModule, ListboxModule, TooltipModule, CurrencyPipe, TranslocoDirective],
  templateUrl: './cost-picker.component.html',
  styleUrl: './cost-picker.component.scss'
})
export class CostPickerComponent {
  private translocoService = inject(TranslocoService);
  private priceCalculationService = inject(PriceCalculationService);

  disabled = input<boolean>(false);
  editAmountsOnly = input<boolean>(false);

  available = input.required<Provision[]>();
  selected = input.required<Provision[]>();
  selectedChange = output<Provision[]>();
  automaticallyManagedServiceTags = input.required<CostTypeTag[]>();

  availableWrapper: Signal<{provision: Provision, disabled: boolean}[]> = computed(() => {
    return this.available().map((item) => ({
      provision: item,
      disabled: this.isManaged(item)
    }));
  });

  availableHeader = input.required<string>();
  selectedHeader = input.required<string>();
  emptyMessage = input.required<string>();

  shipDataForm = input.required<FormGroup>();
  
  datePipe = new DatePipe('en-US');

  quantityEdits = new Subject<void>();
  subscription: Subscription;

  constructor() {
    this.subscription = this.quantityEdits.pipe(debounceTime(500)).subscribe(() => {
      this.selectedChange.emit([...this.selected()]);
    });
  }

  isManaged(item: Provision): boolean {
    return !!item.costType.tag && this.automaticallyManagedServiceTags().includes(item.costType.tag as CostTypeTag);
  }

  costTypePriceForShip(costType: CostTypeDTO): number {
    switch (costType.intervalsNoaField) {
      case IntervalsNoaField.LENGTH: {
        return this.priceCalculationService.getPriceFromIntervals(costType.intervals!, this.shipDataForm().get('length')?.value, costType.price);
      }
      case IntervalsNoaField.GROSS_TONNAGE: {
        return this.priceCalculationService.getPriceFromIntervals(costType.intervals!, this.shipDataForm().get('grossTonnage')?.value, costType.price);
      }
      default: {
        return costType.price;
      }
    }
  }

  provisionPriceForShip(item: Provision) {
    return this.costTypePriceForShip(item.costType) * item.quantities.reduce((a, b) => a * b, 1);
  }

  tooltipText(item: Provision) {
    let costType = item.costType;
    let tooltip = costType.description;

    if(costType.plannedPriceUpdate) {
      let priceUpdate = costType.plannedPriceUpdate;
      tooltip += '\n\n ' + this.translocoService.translate(
        'noa.costPicker.priceUpdateDescription', 
        { 
          price: priceUpdate.price, 
          unit: costType.unit, 
          date: this.datePipe.transform(priceUpdate.date, 'dd/MMM/yyyy') 
        }
      );
    }

    if (this.isManaged(item)) {
      tooltip += '\n\n' + this.translocoService.translate('noa.costPicker.managedServiceTooltip.' + costType.tag);
    }
    
    return tooltip;
  }

  removeItem(item: Provision) {
    if (this.editAmountsOnly() || this.disabled() || this.isManaged(item)) return;
    this.selectedChange.emit(this.selected().filter((selectedItem) => selectedItem.costType.bid !== item.costType.bid));
  }

  selectProvisions(provisions: Provision[]) {
    // Prevent different entries from holding a reference to the same provision object, 
    // which would mean that editing quantities in one entry would affect other entries.
    this.selectedChange.emit(cloneProvisions(provisions));
  }

  onInputKeyDown(event: KeyboardEvent) {
    event.stopPropagation();
    this.quantityEdits.next();
  }

  protected readonly NoaComponent = NoaComponent;
}
