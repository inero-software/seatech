import { Component, computed, inject, input } from '@angular/core';
import { DialogModule } from 'primeng/dialog';
import { FormsModule } from '@angular/forms';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Store } from '@ngrx/store';
import { InvoiceDues } from '../models/form-models';
import { TooltipModule } from 'primeng/tooltip';
import { PriceCalculationService } from '../../../services/pricecalc/price-calculation.service';

@Component({
  selector: 'app-noa-bottom-bar',
  standalone: true,
  imports: [DialogModule, FormsModule, InputTextareaModule, TranslocoDirective, TooltipModule],
  templateUrl: './noa-bottom-bar.component.html',
  styleUrl: './noa-bottom-bar.component.scss',
})
export class NoaBottomBarComponent {
  private store = inject(Store);
  private translocoService = inject(TranslocoService);
  private priceCalculationService = inject(PriceCalculationService);

  invoiceDues = input.required<InvoiceDues>();
  allCurrencies = computed(() => this.getAllCurrencies(this.invoiceDues()));

  Object = Object;

  getTooltip() {
    return this.translocoService.translate(this.priceCalculationService.getTooltipKey(this.invoiceDues())!);
  }

  private getAllCurrencies(invoiceDues: InvoiceDues): string[] {
    let allCurrencies: Set<string> = new Set();

    Object.keys(invoiceDues.duesTotals).forEach((currency) => {
      allCurrencies.add(currency);
    });

    return Array.from(allCurrencies).sort((a, b) => a.localeCompare(b));
  }
}
