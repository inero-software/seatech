import { Component, Input, Output, EventEmitter, inject, input } from '@angular/core';
import {DialogModule} from 'primeng/dialog';
import {TabViewModule} from 'primeng/tabview';
import {TranslocoDirective, TranslocoService} from '@jsverse/transloco';
import { InvoiceDues } from '../../models/form-models';
import { TooltipModule } from 'primeng/tooltip';
import { PriceCalculationService } from '../../../../services/pricecalc/price-calculation.service';
import {StyleClassModule} from 'primeng/styleclass';
import { CostTypeDTO } from '../../../../models/cost-type.model';
import { NgIf } from '@angular/common';
import { ProvisionPriceTableComponent } from "../provision-price-table/provision-price-table.component";

@Component({
  selector: 'app-invoice-dialog-entry',
  templateUrl: './invoice-dialog-entry.component.html',
  standalone: true,
  imports: [
    DialogModule,
    TabViewModule,
    TranslocoDirective,
    TooltipModule,
    StyleClassModule,
    NgIf,
    ProvisionPriceTableComponent
],
  styleUrls: ['./invoice-dialog-entry.component.scss']
})
export class InvoiceDialogEntryComponent {
  private translocoService = inject(TranslocoService);
  private priceCalculationService = inject(PriceCalculationService);

  @Input() visible: boolean = false;
  @Input() allCostTypes: CostTypeDTO[] = [];
  @Input() companyName: string | null | undefined = '';
  @Input() vesselName: string | undefined = '';
  @Output() onHide = new EventEmitter<void>();
  invoiceDues = input.required<InvoiceDues>();

  Object = Object;

  hideDialog() {
    this.onHide.emit();
  }

  headerKey() {
    return this.invoiceDues().shippingDuesBasedOnAis && !this.invoiceDues().calculatedOnFrontend ?
      'noa.invoiceData.header' :
      'noa.invoiceData.headerEstimated';
  }

  getTooltip() {
    return this.translocoService.translate(this.priceCalculationService.getTooltipKey(this.invoiceDues())!);
  }
}
