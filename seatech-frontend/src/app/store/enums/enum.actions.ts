import {createAction, props} from '@ngrx/store';
import { Enums } from '../../models/constants.model';

export const fetchEnums = createAction('[App] Fetch Enums');
export const fetchEnumsSuccess = createAction('[App] Fetch Enums Success', props<{ enums: Enums }>());
export const fetchEnumsError = createAction('[App] Fetch Enums Error');
