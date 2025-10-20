import {createAction, props} from '@ngrx/store';
import { Quay } from '../../models/quay.model';

export const fetchQuays = createAction('[App] Fetch Quays');
export const fetchQuaysSuccess = createAction('[App] Fetch Quays Success', props<{ quays: Quay[] }>());
export const fetchQuaysError = createAction('[App] Fetch Quays Error');
