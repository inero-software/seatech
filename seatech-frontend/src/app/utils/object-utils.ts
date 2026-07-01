import { CostTypeDTO } from "../models/cost-type.model";

// For every target, try to find a source with the same key and copy the fields from the source to the target. 
export function copyFieldsByKey(sources: any[], targets: any[], key: string, fields: string[]) {
    for (const target of targets) {
        const source = sources.find(source => source[key] === target[key]);
        if (source) {
            for (const field of fields) {
                target[field] = source[field];
            }
        }
    }
}

export function updateCostTypeTranslations(sourceCostTypes: CostTypeDTO[], targetCostTypes: CostTypeDTO[]) {
    copyFieldsByKey(sourceCostTypes, targetCostTypes, 'bid', ['name', 'description']);
}

export function anyTruthyField(obj: any): boolean {
  if (Array.isArray(obj)) {
    return obj.some(anyTruthyField);
  }
  else if (typeof obj === 'object' && obj !== null) {
    return Object.values(obj).some(anyTruthyField);
  }
  else {
    // primitive
    return !!obj;
  }
}