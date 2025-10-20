import {createAction, props} from '@ngrx/store';
import { Info } from '../../models/constants.model';

export const fetchInfo = createAction('[App] Fetch Info');
export const fetchInfoSuccess = createAction('[App] Fetch Info Success', props<{ info: Info }>());
export const fetchInfoError = createAction('[App] Fetch Info Error');
