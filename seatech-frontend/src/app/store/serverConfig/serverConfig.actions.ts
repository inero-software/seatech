import {createAction, props} from '@ngrx/store';
import { ServerConfig } from '../../models/constants.model';

export const fetchServerConfig = createAction('[App] Fetch Server Config');
export const fetchServerConfigSuccess = createAction('[App] Fetch Server Config Success', props<{ serverConfig: ServerConfig }>());
export const fetchServerConfigError = createAction('[App] Fetch Server Config Error');
