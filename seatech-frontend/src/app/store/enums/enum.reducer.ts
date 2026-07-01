import { Action, createFeatureSelector, createReducer, createSelector, on } from "@ngrx/store";
import * as enumActions from './enum.actions';
import { Enums } from "../../models/constants.model";
import { NoaSortBy, NoaState, SortDirection } from "../../models/noa.model";
import { CostCategory, CostTypeTag } from "../../models/cost-type.model";

const initialEnums: Enums = {
    costCategory: [],
    costTypeTag: [],
    noaSortBy: [],
    sortDirection: [],
    cargoOperations: [],
    shipType: [],
    noaState: [],
    role: [],
    exportColumn: [],
};

const _enumReducer = createReducer(
    initialEnums,
    on(enumActions.fetchEnumsSuccess,
      (state, {enums}) => ({
        ...state,
        costCategory: enums.costCategory,
        costTypeTag: enums.costTypeTag,
        noaSortBy: enums.noaSortBy,
        sortDirection: enums.sortDirection,
        cargoOperations: enums.cargoOperations,
        shipType: enums.shipType,
        noaState: enums.noaState,
        role: enums.role,
        exportColumn: enums.exportColumn,
    }))
);
  
export function enumReducer(state: Enums | undefined, action: Action) {
    return _enumReducer(state, action);
}

const selectEnumState = createFeatureSelector<Enums>('enums');

export const selectEnums = createSelector(selectEnumState, (state: Enums) => state);
export const selectCostCategory = createSelector(selectEnumState, (state: Enums) => state.costCategory as CostCategory[]);
export const selectCostTypeTag = createSelector(selectEnumState, (state: Enums) => state.costTypeTag as CostTypeTag[]);
export const selectNoaSortBy = createSelector(selectEnumState, (state: Enums) => state.noaSortBy as NoaSortBy[]);
export const selectSortDirection = createSelector(selectEnumState, (state: Enums) => state.sortDirection as SortDirection[]);
export const selectCargoOperations = createSelector(selectEnumState, (state: Enums) => state.cargoOperations);
export const selectShipType = createSelector(selectEnumState, (state: Enums) => state.shipType);
export const selectNoaState = createSelector(selectEnumState, (state: Enums) => state.noaState as NoaState[]);
export const selectRole = createSelector(selectEnumState, (state: Enums) => state.role);
export const selectExportColumn = createSelector(selectEnumState, (state: Enums) => state.exportColumn);
