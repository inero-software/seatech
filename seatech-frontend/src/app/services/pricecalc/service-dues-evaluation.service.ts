import { inject, Injectable } from '@angular/core';
import { Provision } from '../../models/provision.model';
import { ProvisionPriceDTO, QuantityDTO, RecipientDues } from '../../components/noa/models/form-models';
import { PriceCalculationService } from './price-calculation.service';

@Injectable({
  providedIn: 'root'
})
export class ServiceDuesEvaluationService {
  private priceCalculationService = inject(PriceCalculationService);

  public getServiceDues(
    serviceProvisions: Provision[], 
    recipient: string,
    grossTonnage: number | null | undefined,
    length: number | null | undefined
  ): RecipientDues | null {
    if (!serviceProvisions || serviceProvisions.length === 0) return null;

    let serviceDues: ProvisionPriceDTO[] = serviceProvisions.map(serviceProvision => {
      let quantities: QuantityDTO[] | null = null;

      if (serviceProvision.quantities && serviceProvision.quantities.length > 0) {
        for (let i = 0; i < serviceProvision.quantities.length; i++) {
          let units = serviceProvision.costType.units;
          let unit = (units && units.length > i) ? units[i] : null;

          if (!quantities) quantities = [];
          quantities.push({
            amount: serviceProvision.quantities[i].toFixed(2),
            unit: unit?.name || null,
          });
        }
      }

      return ({
        bid: serviceProvision.costType.bid,
        price: this.priceCalculationService.priceOfProvision(serviceProvision, grossTonnage, length).toFixed(2),
        currency: serviceProvision.costType.currency,
        pricePer: serviceProvision.costType.price.toFixed(2),
        quantities
      });
    });

    if (serviceDues.length === 0) return null;

    let totalsNum = this.priceCalculationService.sumPricesOfProvisions(serviceProvisions, grossTonnage, length);

    let totalsStr: {[currency: string]: string} = {};
    for (const currency of Object.keys(totalsNum)) {
      totalsStr[currency] = totalsNum[currency].toFixed(2);
    }

    return {
      dues: serviceDues,
      totals: totalsStr,
      recipient
    };
  }
}
