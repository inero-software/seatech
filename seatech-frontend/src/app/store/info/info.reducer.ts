import { Action, createFeatureSelector, createReducer, createSelector, on } from "@ngrx/store";
import * as infoActions from './info.actions';
import { Info } from "../../models/constants.model";

const initialInfo: Info = {
    portContactEmail: '',
};

const _infoReducer = createReducer(
    initialInfo,
    on(infoActions.fetchInfoSuccess,
      (state, {info}) => ({
        ...state,
        portContactEmail: info.portContactEmail,
    }))
);

export function infoReducer(state: Info | undefined, action: Action) {
    return _infoReducer(state, action);
}

const selectInfoState = createFeatureSelector<Info>('info');

export const selectInfo = createSelector(selectInfoState, (state: Info) => state);
export const selectPortContactEmail = createSelector(selectInfoState, (state: Info) => state.portContactEmail);
