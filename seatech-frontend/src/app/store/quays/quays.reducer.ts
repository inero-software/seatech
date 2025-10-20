import { Action, createFeatureSelector, createReducer, createSelector, on } from "@ngrx/store";
import * as quayActions from './quays.actions';
import { Quay } from "../../models/quay.model";

const _quayReducer = createReducer(
    [] as Quay[],
    on(quayActions.fetchQuaysSuccess, (state, {quays}) => quays),
);

export function quaysReducer(state: Quay[] | undefined, action: Action) {
    return _quayReducer(state, action);
}

const selectQuayState = createFeatureSelector<Quay[]>('quays');

export const selectQuay = createSelector(selectQuayState, (state: Quay[]) => state);
