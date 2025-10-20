import { ActionReducerMap } from "@ngrx/store";
import { Enums, Info } from "../models/constants.model";
import { enumReducer } from "./enums/enum.reducer";
import { infoReducer } from "./info/info.reducer";
import { Quay } from "../models/quay.model";
import { quaysReducer } from "./quays/quays.reducer";

export type AppState = {
    enums: Enums;
    info: Info;
    quays: Quay[];
};

export const appReducer: ActionReducerMap<AppState> = {
    enums: enumReducer,
    info: infoReducer,
    quays: quaysReducer,
}