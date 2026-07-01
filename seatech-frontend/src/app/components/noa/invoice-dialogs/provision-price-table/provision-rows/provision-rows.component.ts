import { Component, input } from '@angular/core';
import { ProvisionPriceDTO, QuantityDTO } from '../../../models/form-models';

@Component({
  selector: 'app-provision-rows',
  standalone: true,
  imports: [],
  templateUrl: './provision-rows.component.html',
})
export class ProvisionRowsComponent {
  provisionPrices = input.required<ProvisionPriceDTO[]>();
  nameOfCostTypeWithBid = input.required<(bid: string) => string | undefined>();

  describeQuantities(quantities: QuantityDTO[] | null): string {
    if (!quantities) return '';
    return quantities.map(q => q.unit ? `${q.amount} ${q.unit}` : q.amount).join(', ');
  }

}
