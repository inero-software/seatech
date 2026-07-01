import { ActionReducerMap } from "@ngrx/store";
import { Enums, ServerConfig } from "../models/constants.model";
import { enumReducer } from "./enums/enum.reducer";
import { serverConfigReducer } from "./serverConfig/serverConfig.reducer";
import { Quay } from "../models/quay.model";
import { quaysReducer } from "./quays/quays.reducer";

export type AppState = {
    enums: Enums;
    serverConfig: ServerConfig;
    quays: Quay[];
};

export const appReducer: ActionReducerMap<AppState> = {
    enums: enumReducer,
    serverConfig: serverConfigReducer,
    quays: quaysReducer,
}