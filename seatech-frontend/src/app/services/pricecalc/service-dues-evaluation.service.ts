import { inject, Injectable } from '@angular/core';
import { Provision } from '../../models/provision.model';
import { ProvisionPriceDTO, RecipientDues } from '../../components/noa/models/form-models';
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

    let serviceDues: ProvisionPriceDTO[] = serviceProvisions.map(serviceProvision => ({
      bid: serviceProvision.costType.bid,
      price: this.priceCalculationService.priceOfProvision(serviceProvision, grossTonnage, length).toFixed(2),
      currency: serviceProvision.costType.currency
    }));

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
