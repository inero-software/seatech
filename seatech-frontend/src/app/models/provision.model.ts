import { CostTypeDTO } from "./cost-type.model";

export interface Provision {
  costType: CostTypeDTO;
  quantities: number[];
  recipient: string | null;
  commodityDirection: CommodityDirection | null;
};

export enum CommodityDirection {
  LOADING = 'LOADING',
  DISCHARGING = 'DISCHARGING',
};

export interface ProvisionQuantity {
  quantity: number;
  unit: string;
}

export interface ProvisionDTO {
  costTypeBid: string;
  quantities: ProvisionQuantity[];
  recipient: string | null;
  commodityDirection: CommodityDirection | null;
}

export function costTypeToProvision(costType: CostTypeDTO): Provision {
    return {
      costType: costType,
      quantities: Array(Math.max(costType.units.length, 1)).fill(1),
      recipient: null,
      commodityDirection: null,
    };
}

export function mapCostTypeToProvisionWithQuantities(costTypes: CostTypeDTO[], provisionDTOs: ProvisionDTO[]): Provision[] {
  return provisionDTOs.map(provisionDTO => {
    const matchingCostType = costTypes.find(costType => costType.bid === provisionDTO.costTypeBid);
    if (matchingCostType) {
      const provision = costTypeToProvision(matchingCostType);
      provision.quantities = provisionDTO.quantities.map(q => q.quantity);
      return provision;
    }
    return null;
  }).filter(provision => provision !== null) as Provision[];
}

export function cloneProvisions(provisions: Provision[]): Provision[] {
  return provisions.map((provision) => cloneProvision(provision));
}

export function cloneProvision(provision: Provision): Provision {
  return {
    costType: provision.costType,
    quantities: [...provision.quantities],
    recipient: provision.recipient,
    commodityDirection: provision.commodityDirection,
  }
}