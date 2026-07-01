import { inject, Injectable } from '@angular/core';
import { Provision } from '../../models/provision.model';
import { CostTypeDTO } from '../../models/cost-type.model';
import { ProvisionPriceDTO, RecipientDues } from '../../components/noa/models/form-models';
import { PriceCalculationService } from './price-calculation.service';

type TempProvisionData = {costType: CostTypeDTO, tons: number, price: number, currency: string};

@Injectable({
  providedIn: 'root'
})
export class CommodityDuesEvaluationService {
  private priceCalculationService = inject(PriceCalculationService);

  private summarizeCommoditiesByRecipient(commodityProvisions: Provision[], grossTonnage: number | null | undefined, length: number | null | undefined) {
    return commodityProvisions
    .map(p => ({
      costType: p.costType,
      tons: p.quantities.reduce((total, quantity) => total * quantity, 1),
      price: this.priceCalculationService.priceOfProvision(p, grossTonnage, length),
      currency: p.costType.currency,
      recipient: p.recipient || ''
    }))
    .reduce((acc, item) => {
      if (!acc[item.recipient]) {
        acc[item.recipient] = [];
      }
      acc[item.recipient].push(item);
      return acc;
    }, {} as {[recipient: string]: TempProvisionData[]});
  }

  private addIspsFeeForRecipients(tempDataByRecipient: {[recipient: string]: TempProvisionData[]}, ispsFeeByCurrency: {[currency: string]: CostTypeDTO}) {
    Object.keys(tempDataByRecipient).forEach(recipient => {
      let dues = tempDataByRecipient[recipient];
      let totalTonsByCurrency: {[currency: string]: number} = {};

      dues.forEach(d => {
        totalTonsByCurrency[d.currency] = (totalTonsByCurrency[d.currency] || 0) + d.tons;
      });

      Object.keys(totalTonsByCurrency).forEach(currency => {
        let ispsFee = ispsFeeByCurrency[currency];
        if (ispsFee && totalTonsByCurrency[currency] > 0) {
          dues.push({
            costType: ispsFee,
            tons: totalTonsByCurrency[currency],
            price: ispsFee.price * totalTonsByCurrency[currency],
            currency
          });
        }
      });
    });
  }

  private tempDataToRecipientDues(recipient: string, dues: TempProvisionData[]): RecipientDues {
    let duesByCurrency: {[currency: string]: number} = {};
    let commodityDues: ProvisionPriceDTO[] = [];

    dues.forEach(d => {
      commodityDues.push({
        bid: d.costType.bid,
        price: d.price.toFixed(2),
        currency: d.currency,
        pricePer: d.costType.price.toFixed(2),
        quantities: [{amount: d.tons.toFixed(2), unit: 'ton'}]
      });
      duesByCurrency[d.currency] = (duesByCurrency[d.currency] || 0) + d.price;
    });

    let totals: {[currency: string]: string} = {};
    for (const currency of Object.keys(duesByCurrency)) {
      totals[currency] = duesByCurrency[currency].toFixed(2);
    }

    return {
      dues: commodityDues,
      totals,
      recipient
    };
  }

  public getCommodityDues(
    commodityProvisions: Provision[], 
    ispsFeeByCurrency: {[currency: string]: CostTypeDTO}, 
    grossTonnage: number | null | undefined, 
    length: number | null | undefined
  ): RecipientDues[] {
    if (!commodityProvisions || commodityProvisions.length === 0) return [];

    let tempDataByRecipient: {[recipient: string]: TempProvisionData[]} = this.summarizeCommoditiesByRecipient(commodityProvisions, grossTonnage, length);
    this.addIspsFeeForRecipients(tempDataByRecipient, ispsFeeByCurrency);

    return Object.keys(tempDataByRecipient).map(recipient => {
      let dues = tempDataByRecipient[recipient];
      return this.tempDataToRecipientDues(recipient, dues);
    });
  }
}
