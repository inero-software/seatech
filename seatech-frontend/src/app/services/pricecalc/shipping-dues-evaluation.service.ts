import { inject, Injectable } from '@angular/core';
import { CostCategory, CostTypeDTO, ShippingDueRuleOperation, ShippingDueRulesConditionDTO, ShippingDueRulesMultiplyByDTO, ShippingDueRuleValueToCheck, ShippingDueRuleValueToMultiply } from '../../models/cost-type.model';
import { ProvisionPriceDTO, QuantityDTO } from '../../components/noa/models/form-models';
import { datesBetween, daysBetween } from '../../utils/date-utils';
import { PriceCalculationService } from './price-calculation.service';

@Injectable({
  providedIn: 'root'
})
export class ShippingDuesEvaluationService {
  private priceCalculationService = inject(PriceCalculationService);

  private conditionsMatch(conditions: ShippingDueRulesConditionDTO[], anyMatch: boolean, days: number, entries: number, shipType: string): boolean {
    for (const condition of conditions) {
      let matches: boolean;

      switch (condition.valueToCheck) {
        case ShippingDueRuleValueToCheck.DAYS:
          matches = this.numericalConditionMatches(condition, days);
          break;
        case ShippingDueRuleValueToCheck.ENTRIES:
          matches = this.numericalConditionMatches(condition, entries);
          break;
        case ShippingDueRuleValueToCheck.SHIP_TYPE:
          matches = this.stringConditionMatches(condition, shipType);
          break;
      }

      if (anyMatch && matches) {
        return true;
      } else if (!anyMatch && !matches) {
        return false;
      }
    }

    return !anyMatch;
  }


  private numericalConditionMatches(condition: ShippingDueRulesConditionDTO, value: number): boolean {
    let compareTo = condition.numValueToCompare || 0;

    switch (condition.operation) {
      case ShippingDueRuleOperation.EQUAL:
        return value === compareTo;
      case ShippingDueRuleOperation.GREATER_THAN_OR_EQUAL:
        return value >= compareTo;
      case ShippingDueRuleOperation.LESS_THAN_OR_EQUAL:
        return value <= compareTo;
    }
  }

  private stringConditionMatches(condition: ShippingDueRulesConditionDTO, value: string): boolean {
    let compareTo = condition.strValueToCompare;

    switch (condition.operation) {
      case ShippingDueRuleOperation.EQUAL: 
        return value === compareTo;
      case ShippingDueRuleOperation.GREATER_THAN_OR_EQUAL:
        return false;
      case ShippingDueRuleOperation.LESS_THAN_OR_EQUAL:
        return false;
    };
  }

  private createQuantityDTO(value: number, unit: string, mult: ShippingDueRulesMultiplyByDTO): QuantityDTO {
    if (mult.valueOffset && mult.valueOffset !== 0) {
      value = value + mult.valueOffset;
      let operation = mult.valueOffset > 0 ? "+" : "-";
      unit += " (" + operation + Math.abs(mult.valueOffset) + ")";
    }

    if (mult.valueMinimum > value) {
      value = mult.valueMinimum;
      unit = unit + " (min " + mult.valueMinimum + ")";
    }

    return {
      amount: value.toFixed(2),
      unit: unit
    };
  }

  private evaluateShippingDue(ct: CostTypeDTO, grossTonnage: number | null | undefined, length: number | null | undefined, days: number): ProvisionPriceDTO {
    let price: number = this.priceCalculationService.priceOfCostType(ct, grossTonnage, length);
    let pricePer: string = price.toFixed(2);
    let quantities: QuantityDTO[] = [];

    if (!ct.shippingDueRules?.multipliers || ct.shippingDueRules.multipliers.length === 0) {
      return {
        bid: ct.bid,
        price: price.toFixed(2),
        currency: ct.currency,
        pricePer,
        quantities: null
      };
    }

    price = ct.shippingDueRules.multipliers.reduce((acc, mult) => {
      let multiplyBy: number;

      switch (mult.valueToMultiplyBy) {
        case ShippingDueRuleValueToMultiply.GT:
          quantities.push(this.createQuantityDTO(grossTonnage || 0, 'GT', mult));
          multiplyBy = grossTonnage || 0;
          break;
        case ShippingDueRuleValueToMultiply.DAYS:
          quantities.push(this.createQuantityDTO(days, 'days', mult));
          multiplyBy = days;
          break;
        default:
          multiplyBy = 1;
      }

      let value = multiplyBy + mult.valueOffset;
      if (value < mult.valueMinimum) {
        value = mult.valueMinimum;
      }

      return acc * value;
    }, price);

    return {
      bid: ct.bid,
      price: price.toFixed(2),
      currency: ct.currency,
      pricePer,
      quantities: quantities.length > 0 ? quantities : null
    };
  }

  public calculateShippingDues(
    shippingDues: CostTypeDTO[] | null,
    eta: Date | null | undefined,
    etd: Date | null | undefined,
    aisArrival: Date | null | undefined,
    aisDeparture: Date | null | undefined,
    grossTonnage: number | null | undefined,
    length: number | null | undefined,
    entries: number,
    shipType: string,
    calculateDaysByHours: boolean,
  ): {shippingDuesBasedOnAis: boolean, dues: ProvisionPriceDTO[]} {
    if (!shippingDues || !grossTonnage || !length) return { dues: [], shippingDuesBasedOnAis: false };

    let period = this.getShippingDuesPeriod(eta, etd, aisArrival, aisDeparture);
    if (!period.from || !period.to) {
      return { dues: [], shippingDuesBasedOnAis: false };
    }

    let days = calculateDaysByHours
        ? daysBetween(period.from, period.to)
        : datesBetween(period.from, period.to);
    
    let dues = this.evaluateShippingDues(
      shippingDues, ct => !ct.shippingDueRules!.perNoa || entries == 1, 
      days, entries, shipType, grossTonnage, length
    );

    return {dues, shippingDuesBasedOnAis: period.shippingDuesBasedOnAis};
  }

  public calculateSharedShippingDues(
    shippingDues: CostTypeDTO[] | null, 
    summedDays: number, 
    entries: number, 
    grossTonnage: number | null | undefined, 
    length: number | null | undefined,
    shipType: string,
  ): ProvisionPriceDTO[] {
    if (!shippingDues || !grossTonnage || !length) return [];

    return this.evaluateShippingDues(
      shippingDues, ct => ct.shippingDueRules!.perNoa && entries > 1, 
      summedDays, entries, shipType, grossTonnage, length
    );
  }

  private evaluateShippingDues(
    allShippingDues: CostTypeDTO[], 
    extraFilter: (costType: CostTypeDTO) => boolean, 
    days: number, 
    entries: number, 
    shipType: string, 
    grossTonnage: number, 
    length: number): ProvisionPriceDTO[] {

    return allShippingDues
        .filter(ct => !ct.disabled && ct.type === CostCategory.SHIPPING_DUE && !!ct.shippingDueRules)
        .filter(extraFilter)
        .filter(ct => this.conditionsMatch(ct.shippingDueRules!.conditions, ct.shippingDueRules!.anyCondition, days, entries, shipType))
        .map(ct => this.evaluateShippingDue(ct, grossTonnage, length, days))
  }

  getShippingDuesPeriod(
    eta: Date | null | undefined, 
    etd: Date | null | undefined,
    aisArrival: Date | null | undefined,
    aisDeparture: Date | null | undefined
  ): {from: Date | null, to: Date | null, shippingDuesBasedOnAis: boolean} {
    let shippingDuesBasedOnAis = false;
    let from: Date | null = null;
    let to: Date | null = null;

    if (aisArrival && aisDeparture) {
      from = aisArrival;
      to = aisDeparture;
      shippingDuesBasedOnAis = true;
    } 
    else if (eta && etd) {
      from = eta;
      to = etd;
      shippingDuesBasedOnAis = false;
    }
    
    return { from, to, shippingDuesBasedOnAis };
  }
}
