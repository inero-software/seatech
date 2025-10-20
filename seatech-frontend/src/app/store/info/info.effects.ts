import { inject, Injectable } from '@angular/core';
import * as infoActions from './info.actions';
import { catchError, map, switchMap } from 'rxjs/operators';
import { of } from 'rxjs';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ConstantsService } from '../../services/constants.service';

@Injectable()
export class InfoEffects {
  private constantsService = inject(ConstantsService);
  private actions$ = inject(Actions);

  fetchInfo$ = createEffect(() =>
    this.actions$.pipe(
      ofType(infoActions.fetchInfo),
      switchMap(() => this.constantsService.getInfo().pipe(
          map((info) => infoActions.fetchInfoSuccess({ info })),
          catchError(() => of(infoActions.fetchInfoError()))
      )),
    ),
  );
}
