import { inject, Injectable } from '@angular/core';
import { CostTypeDTO } from '../../models/cost-type.model';
import { Provision } from '../../models/provision.model';
import { InvoiceDues } from '../../components/noa/models/form-models';
import { CommodityDuesEvaluationService } from './commodity-dues-evaluation.service';
import { PriceCalculationService } from './price-calculation.service';
import { ShippingDuesEvaluationService } from './shipping-dues-evaluation.service';
import { ServiceDuesEvaluationService } from './service-dues-evaluation.service';

@Injectable({
  providedIn: 'root'
})
export class InvoiceDuesService {
  private commodityDuesEvaluationService = inject(CommodityDuesEvaluationService);
  private serviceDuesEvaluationService = inject(ServiceDuesEvaluationService);
  private shippingDuesEvaluationService = inject(ShippingDuesEvaluationService);
  private priceCalculationService = inject(PriceCalculationService);

  private sortInvoiceDuesLists(invoiceDues: InvoiceDues) {
    if (invoiceDues.serviceDues) {
      invoiceDues.serviceDues.dues.sort((a, b) => a.currency.localeCompare(b.currency));
    }
    invoiceDues.commodityDues.sort((a, b) => a.recipient.localeCompare(b.recipient));
    invoiceDues.commodityDues.forEach(recipientDues =>
      recipientDues.dues.sort((a, b) => a.currency.localeCompare(b.currency))
    );
  }

  private registerCommodityDues(
    invoiceDues: InvoiceDues,
    commodities: Provision[], 
    ispsFeeByCurrency: {[currency: string]: CostTypeDTO}, 
    grossTonnage: number | null | undefined, 
    length: number | null | undefined
  ): {[currency: string]: number} {

    let commodityDues = this.commodityDuesEvaluationService.getCommodityDues(commodities, ispsFeeByCurrency, grossTonnage, length);

    let commoditiesTotal = commodityDues
        .map(cd => cd.totals)
        .map(totals => Object.entries(totals)
          .reduce((acc, [currency, value]) => {
            acc[currency] = parseFloat(value);
            return acc;
          }, {} as {[currency: string]: number}))
        .reduce((acc, current) => this.priceCalculationService.addTotalsByCurrency(acc, current), {} as {[currency: string]: number});

    invoiceDues.commodityDues = commodityDues;
    invoiceDues.commodityDuesTotals = this.priceCalculationService.formatTotals(commoditiesTotal);

    return commoditiesTotal;
  }

  private registerShippingDues(
    invoiceDues: InvoiceDues,
    shippingDuesCostTypes: CostTypeDTO[] | null,
    eta: Date | null | undefined,
    etd: Date | null | undefined,
    aisArrival: Date | null | undefined,
    aisDeparture: Date | null | undefined,
    grossTonnage: number | null | undefined,
    length: number | null | undefined,
    entries: number,
    shipType: string,
    calculateDaysByHours: boolean,
  ) {
    let {dues: shippingDues, shippingDuesBasedOnAis} = this.shippingDuesEvaluationService.calculateShippingDues(shippingDuesCostTypes, eta, etd, aisArrival, aisDeparture, grossTonnage, length, entries, shipType, calculateDaysByHours);
    let shippingDuesTotals = this.priceCalculationService.sumPrices(shippingDues);

    invoiceDues.shippingDues = shippingDues;
    invoiceDues.shippingDuesTotals = this.priceCalculationService.formatTotals(shippingDuesTotals);
    invoiceDues.shippingDuesBasedOnAis = shippingDuesBasedOnAis;

    return shippingDuesTotals;
  }

  private registerSharedShippingDues(
    invoiceDues: InvoiceDues,
    shippingDuesCostTypes: CostTypeDTO[] | null, 
    summedDaysAllEntries: number, 
    entries: number, 
    grossTonnage: number | null | undefined, 
    length: number | null | undefined,
    shipType: string
  ) {
    let sharedShippingDues = this.shippingDuesEvaluationService.calculateSharedShippingDues(shippingDuesCostTypes, summedDaysAllEntries, entries, grossTonnage, length, shipType);
    let sharedShippingDuesTotals = this.priceCalculationService.sumPrices(sharedShippingDues);

    invoiceDues.sharedShippingDues = sharedShippingDues;
    invoiceDues.sharedShippingDuesTotals = this.priceCalculationService.formatTotals(sharedShippingDuesTotals);
  }

  private registerServiceDues(
    invoiceDues: InvoiceDues,
    services: Provision[], 
    issuerName: string,
    grossTonnage: number | null | undefined,
    length: number | null | undefined
  ) {
    let serviceDues = this.serviceDuesEvaluationService.getServiceDues(services, issuerName, grossTonnage, length);
    invoiceDues.serviceDues = serviceDues;

    if (!serviceDues) {
      return {};
    }

    return Object.entries(serviceDues.totals)
      .reduce((acc, [currency, value]) => {
        acc[currency] = parseFloat(value);
        return acc;
      }, {} as {[currency: string]: number});
  }

  getInvoiceDues(
    shippingDuesCostTypes: CostTypeDTO[] | null, 
    eta: Date | null | undefined, 
    etd: Date | null | undefined,
    aisArrival: Date | null | undefined,
    aisDeparture: Date | null | undefined,
    grossTonnage: number | null | undefined,
    length: number | null | undefined,
    commodities: Provision[],
    ispsFeeByCurrency: {[currency: string]: CostTypeDTO},
    services: Provision[],
    issuerName: string,
    entries: number,
    summedDaysAllEntries: number,
    shipType: string | null | undefined,
    calculateDaysByHours: boolean,
  ): InvoiceDues {
    shipType = shipType || "OTHER";

    let invoiceDues: InvoiceDues = {
      commodityDues: [],
      shippingDues: [],
      sharedShippingDues: [],
      serviceDues: null,
      commodityDuesTotals: {},
      shippingDuesTotals: {},
      sharedShippingDuesTotals: {},
      duesTotals: {},
      shippingDuesBasedOnAis: false,
      calculatedOnFrontend: true,
    };

    let commoditiesTotal = this.registerCommodityDues(invoiceDues, commodities, ispsFeeByCurrency, grossTonnage, length);
    let shippingDuesTotals = this.registerShippingDues(invoiceDues, shippingDuesCostTypes, eta, etd, aisArrival, aisDeparture, grossTonnage, length, entries, shipType, calculateDaysByHours);
    let serviceDuesTotals = this.registerServiceDues(invoiceDues, services, issuerName, grossTonnage, length);
    this.registerSharedShippingDues(invoiceDues, shippingDuesCostTypes, summedDaysAllEntries, entries, grossTonnage, length, shipType);
    
    let totals = this.priceCalculationService.addTotalsByCurrency(commoditiesTotal, shippingDuesTotals);
    totals = this.priceCalculationService.addTotalsByCurrency(totals, serviceDuesTotals);

    invoiceDues.duesTotals = this.priceCalculationService.formatTotals(totals);

    this.sortInvoiceDuesLists(invoiceDues);
    return invoiceDues;
  }
}
