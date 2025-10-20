import { inject, Injectable } from '@angular/core';
import * as quaysActions from './quays.actions';
import { catchError, map, switchMap } from 'rxjs/operators';
import { of } from 'rxjs';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { QuayService } from '../../services/quay.service';

@Injectable()
export class QuaysEffects {
  private quayService = inject(QuayService);
  private actions$ = inject(Actions);

  fetchQuays$ = createEffect(() =>
    this.actions$.pipe(
      ofType(quaysActions.fetchQuays),
      switchMap(() => this.quayService.getQuays().pipe(
          map((quays) => quaysActions.fetchQuaysSuccess({ quays })),
          catchError(() => of(quaysActions.fetchQuaysError()))
      )),
    ),
  );
}
