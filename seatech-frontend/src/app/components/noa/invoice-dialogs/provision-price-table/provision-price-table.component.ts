import { Component, input } from '@angular/core';
import { ProvisionPriceDTO, QuantityDTO } from '../../models/form-models';
import { TranslocoDirective } from '@jsverse/transloco';
import { CostTypeDTO } from '../../../../models/cost-type.model';
import { HeaderRowComponent } from "./header-row/header-row.component";
import { ProvisionRowsComponent } from './provision-rows/provision-rows.component';
import { TotalRowsComponent } from './total-rows/total-rows.component';

@Component({
  selector: 'app-provision-price-table',
  standalone: true,
  imports: [TranslocoDirective, HeaderRowComponent, ProvisionRowsComponent, TotalRowsComponent],
  templateUrl: './provision-price-table.component.html',
  styleUrl: './provision-price-table.component.scss'
})
export class ProvisionPriceTableComponent {
  provisionPrices = input.required<ProvisionPriceDTO[]>();
  totals = input.required<{[currency: string]: string}>();
  allCostTypes = input.required<CostTypeDTO[]>();

  nameOfCostTypeWithBid(bid: string): string | undefined {
    return this.allCostTypes().find((ct) => ct.bid === bid)?.name;
  }

  Object = Object;
}
