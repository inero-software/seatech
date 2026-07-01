import { Injectable } from '@angular/core';
import { Provision } from '../../models/provision.model';
import { CostTypeDTO, CostTypeIntervalDTO, IntervalsNoaField } from '../../models/cost-type.model';
import { InvoiceDues, ProvisionPriceDTO } from '../../components/noa/models/form-models';

@Injectable({
  providedIn: 'root'
})
export class PriceCalculationService {
  getPriceFromIntervals(intervals: CostTypeIntervalDTO[], value: number | null | undefined, defaultPrice: number): number {
    if (!intervals || intervals.length === 0 || value === null || value === undefined) {
      return defaultPrice;
    }
  
    const interval = intervals.find(i => (i.from === null || value >= i.from) && (i.to === null || value < i.to));
    
    return interval ? interval.price : defaultPrice;
  }

  public priceOfCostType(ct: CostTypeDTO, grossTonnage: number | null | undefined, length: number | null | undefined): number {
    switch (ct.intervalsNoaField) {
      case IntervalsNoaField.LENGTH: {
        return this.getPriceFromIntervals(ct.intervals!, length, ct.price);
      }
      case IntervalsNoaField.GROSS_TONNAGE: {
        return this.getPriceFromIntervals(ct.intervals!, grossTonnage, ct.price);
      }
      default: {
        return ct.price;
      }
    }
  }

  public priceOfProvision(provision: Provision, grossTonnage: number | null | undefined, length: number | null | undefined): number {
    let quantities = 1;
    provision.quantities.forEach(q => quantities *= q);

    return quantities * this.priceOfCostType(provision.costType, grossTonnage, length);
  }

  public sumPricesOfProvisions(provisions: Provision[], grossTonnage: number | null | undefined, length: number | null | undefined): {[currency: string]: number } {
    if (!provisions) {
      return {};
    }

    const result: {[currency: string]: number } = {};

    for (const provision of provisions) {
      const currency = provision.costType.currency;

      const currentSum = result[currency] || 0;
      result[currency] = currentSum + this.priceOfProvision(provision, grossTonnage, length);
    }

    return result;
  }

  public sumPrices(prices: ProvisionPriceDTO[]) {
    const result: {[currency: string]: number } = {};
    for (const price of prices) {
      const currency = price.currency;
      const currentSum = result[currency] || 0;
      result[currency] = currentSum + parseFloat(price.price);
    }
    return result;
  }

  public addTotalsByCurrency(
    totals1: {[currency: string]: number },
    totals2: {[currency: string]: number }
  ) {
    const result: {[currency: string]: number } = {};

    for (const currency of Object.keys(totals1)) {
      result[currency] = (result[currency] || 0) + totals1[currency];
    }
    for (const currency of Object.keys(totals2)) {
      result[currency] = (result[currency] || 0) + totals2[currency];
    }

    return result;
  }

  public formatTotals(totals: {[currency: string]: number }): {[currency: string]: string} {
    const formattedTotals: {[currency: string]: string} = {};
    for (const currency of Object.keys(totals)) {
      formattedTotals[currency] = totals[currency].toFixed(2);
    }
    return formattedTotals;
  }

  public getTooltipKey(invoiceDues: InvoiceDues): string | undefined {
    let frontend = invoiceDues.calculatedOnFrontend;
    let ais = invoiceDues.shippingDuesBasedOnAis;

    return this.getTooltipKeyFlags(frontend, ais);
  }

  public getTooltipKeyFlags(frontend: boolean | undefined, ais: boolean | undefined): string | undefined {
    let key: string;

    if (ais && !frontend) return undefined;
    else if (ais && frontend) key = 'aisFrontend';
    else if (!ais && frontend) key = 'estimatedFrontend';
    else key = 'estimatedBackend';

    
    return 'noa.invoiceData.tooltip.' + key;
  }
}
