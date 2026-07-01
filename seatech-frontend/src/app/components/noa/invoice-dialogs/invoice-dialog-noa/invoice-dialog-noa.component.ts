import { Component, computed, EventEmitter, inject, input, Input, Output } from '@angular/core';
import { TranslocoDirective, TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { DialogModule } from 'primeng/dialog';
import { CostTypeDTO } from '../../../../models/cost-type.model';
import { NoaDTO } from '../../models/form-models';
import { PriceCalculationService } from '../../../../services/pricecalc/price-calculation.service';
import { TooltipModule } from 'primeng/tooltip';
import { HeaderRowComponent } from "../provision-price-table/header-row/header-row.component";
import { ProvisionRowsComponent } from '../provision-price-table/provision-rows/provision-rows.component';
import { TotalRowsComponent } from '../provision-price-table/total-rows/total-rows.component';
import { SectionRowComponent } from "../provision-price-table/section-row/section-row.component";

@Component({
  selector: 'app-invoice-dialog-noa',
  standalone: true,
  imports: [DialogModule, TranslocoDirective, TooltipModule, HeaderRowComponent, ProvisionRowsComponent, TotalRowsComponent, SectionRowComponent, TranslocoPipe],
  templateUrl: './invoice-dialog-noa.component.html',
  styleUrl: './invoice-dialog-noa.component.scss'
})
export class InvoiceDialogNoaComponent {
  Object = Object;
  
  private priceCalculationService = inject(PriceCalculationService);
  private translocoService = inject(TranslocoService);

  @Input() visible: boolean = false;
  @Input() allCostTypes: CostTypeDTO[] = [];
  @Input() companyName: string | null | undefined = '';
  @Input() vesselName: string | undefined = '';
  @Output() onHide = new EventEmitter<void>();
  noa = input.required<NoaDTO>();

  aggInv = computed(() => this.noa().aggregateInvoiceDues!);

  getAggregatedFlags(): {frontend: boolean, ais: boolean} | null {
    if (!this.noa().aggregateInvoiceDues) return null;

    let frontend = false;
    let ais = true;

    for (const entry of this.noa().entries) {
      if (!entry.invoiceDues) continue;

      if (entry.invoiceDues.calculatedOnFrontend) {
        frontend = true;
      }

      if (!entry.invoiceDues.shippingDuesBasedOnAis) {
        ais = false;
      }
    }

    return {frontend, ais};
  }

  isEstimated(): boolean {
    let {frontend, ais} = this.getAggregatedFlags() || {frontend: true, ais: false};

    return !ais || frontend;
  }

  getTooltip() {
    let {frontend, ais} = this.getAggregatedFlags() || {frontend: true, ais: false};
    const tooltipKey = this.priceCalculationService.getTooltipKeyFlags(frontend, ais);
    return tooltipKey ? this.translocoService.translate(tooltipKey) : '';
  }

  nameOfCostTypeWithBid(bid: string): string | undefined {
    return this.allCostTypes.find((ct) => ct.bid === bid)?.name;
  }
}
