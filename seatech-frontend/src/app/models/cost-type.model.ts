// Keep in sync with classes from pl.inero.seatech.cost_type.boundary.controllers.dto

export interface CostTypeDTO {
  bid: string;
  name: string;
  description: string;
  price: number;
  currency: string;
  intervalsNoaField: IntervalsNoaField | null;
  intervals: CostTypeIntervalDTO[] | null;
  unit: string;
  units: UnitDTO[];
  quayBids: string[];
  type: CostCategory;
  tag: CostTypeTag | null;
  plannedPriceUpdate: PlannedPriceUpdateDTO | null;
  disabled: boolean;
  shippingDueRules: ShippingDueRulesDTO | null;
}

export interface PlannedPriceUpdateDTO {
  price: number;
  intervals: CostTypeIntervalDTO[] | null;
  date: Date;
}

export interface CostTypeEditDTO {
  bid: string;
  quayBids: string[] | null;
  priceUpdate: PlannedPriceUpdateDTO | null;
  rules: ShippingDueRulesDTO | null;
}

export interface TranslationDTO {
  name: string;
  description: string;
  locale: string;
}

export interface CostTypeIntervalDTO {
  from: number | null;
  to: number | null;
  price: number;
}

export enum CostCategory {
  SERVICE = 'SERVICE',
  COMMODITY_DUE = 'COMMODITY_DUE',
  SHIPPING_DUE = 'SHIPPING_DUE',
}

export enum CostTypeTag {
  SINGLE_CALL = "SINGLE_CALL",
  OVER_6_DAYS = "OVER_6_DAYS",
  MONTHLY_CALL = "MONTHLY_CALL",
  NO_UNITS_EXAMPLE = "NO_UNITS_EXAMPLE",
  ONE_UNIT_EXAMPLE = "ONE_UNIT_EXAMPLE",
  TWO_UNITS_EXAMPLE = "TWO_UNITS_EXAMPLE",
  ISPS_FEE = "ISPS_FEE",
  EXTERNAL_CRANE_USAGE = "EXTERNAL_CRANE_USAGE",
  VARIABLE_ELECTRICITY = "VARIABLE_ELECTRICITY",
}

export enum IntervalsNoaField {
  LENGTH = 'LENGTH',
  GROSS_TONNAGE = 'GROSS_TONNAGE',
}

export const ALL_INTERVAL_NOA_FIELDS: IntervalsNoaField[] = [
  IntervalsNoaField.LENGTH,
  IntervalsNoaField.GROSS_TONNAGE,
];

export interface CostTypeCreationDTO {
  translations: TranslationDTO[];
  price: number;
  currency: string;
  intervalsNoaField: IntervalsNoaField | null;
  intervals: CostTypeIntervalDTO[] | null;
  units: UnitDTO[];
  quayBids: string[];
  type: CostCategory;
  shippingDueRules: ShippingDueRulesDTO | null;
}

export interface ShippingDueRulesDTO {
  perNoa: boolean;
  anyCondition: boolean;
  conditions: ShippingDueRulesConditionDTO[];
  multipliers: ShippingDueRulesMultiplyByDTO[];
}

export interface ShippingDueRulesConditionDTO {
  valueToCheck: ShippingDueRuleValueToCheck;
  numValueToCompare: number | null;
  strValueToCompare: string | null;
  operation: ShippingDueRuleOperation;
}

export enum ShippingDueRuleValueToCheck {
  ENTRIES = 'ENTRIES',
  DAYS = 'DAYS',
  SHIP_TYPE = 'SHIP_TYPE',
}

export const ALL_SHIPPING_DUE_RULES_VALUE_TO_CHECK: ShippingDueRuleValueToCheck[] = [
  ShippingDueRuleValueToCheck.ENTRIES,
  ShippingDueRuleValueToCheck.DAYS,
  ShippingDueRuleValueToCheck.SHIP_TYPE,
];

export enum ShippingDueRuleOperation {
  EQUAL = 'EQUAL',
  GREATER_THAN_OR_EQUAL = 'GREATER_THAN_OR_EQUAL',
  LESS_THAN_OR_EQUAL = 'LESS_THAN_OR_EQUAL',
}

export const ALL_SHIPPING_DUE_RULES_OPERATIONS: ShippingDueRuleOperation[] = [
  ShippingDueRuleOperation.EQUAL,
  ShippingDueRuleOperation.GREATER_THAN_OR_EQUAL,
  ShippingDueRuleOperation.LESS_THAN_OR_EQUAL,
];

export interface ShippingDueRulesMultiplyByDTO {
  valueToMultiplyBy: ShippingDueRuleValueToMultiply;
  valueOffset: number;
  valueMinimum: number;
}

export enum ShippingDueRuleValueToMultiply {
  GT = 'GT',
  DAYS = 'DAYS'
}

export const ALL_SHIPPING_DUE_RULES_VALUE_TO_MULTIPLY: ShippingDueRuleValueToMultiply[] = [
  ShippingDueRuleValueToMultiply.GT,
  ShippingDueRuleValueToMultiply.DAYS,
];

export interface UnitDTO {
  name: string;
  decimalPlaces: number;
  stepSize: number;
}
