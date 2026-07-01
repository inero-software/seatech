import { Action, createFeatureSelector, createReducer, createSelector, on } from "@ngrx/store";
import * as serverConfigActions from './serverConfig.actions';
import { ServerConfig } from "../../models/constants.model";

const initialServerConfig: ServerConfig = {
    portContactEmail: '',
    features: {
        defaultEtd: null,
        documentUpload: null,
        calculateDaysByHours: false,
        defaultCallPurpose: null,
        defaultCargoOperations: null,
        nextPortOptional: false,
        lastPortOptional: false,
        sendMapScreenshotInEmailAfterConfirm: false,
        defaultExportColumns: [],
    }
};

const _serverConfigReducer = createReducer(
    initialServerConfig,
    on(serverConfigActions.fetchServerConfigSuccess,
      (state, {serverConfig}) => ({
          ...state,
          portContactEmail: serverConfig.portContactEmail,
          features: serverConfig.features,
    }))
);

export function serverConfigReducer(state: ServerConfig | undefined, action: Action) {
    return _serverConfigReducer(state, action);
}

const selectServerConfigState = createFeatureSelector<ServerConfig>('serverConfig');

export const selectServerConfig = createSelector(selectServerConfigState, (state: ServerConfig) => state);
export const selectPortContactEmail = createSelector(selectServerConfigState, (state: ServerConfig) => state.portContactEmail);
export const selectServerFeatures = createSelector(selectServerConfigState, (state: ServerConfig) => state.features);
export const selectDefaultEtd = createSelector(selectServerConfigState, (state: ServerConfig) => state.features.defaultEtd);
export const selectDocumentUploadSettings = createSelector(selectServerConfigState, (state: ServerConfig) => state.features.documentUpload);
export const selectDefaultExportColumns = createSelector(selectServerConfigState, (state: ServerConfig) => state.features.defaultExportColumns);
