import { inject, Injectable } from '@angular/core';
import * as enumActions from './enum.actions';
import { catchError, map, switchMap } from 'rxjs/operators';
import { of } from 'rxjs';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ConstantsService } from '../../services/constants.service';

@Injectable()
export class EnumEffects {
  private constantsService = inject(ConstantsService);
  private actions$ = inject(Actions);

  fetchEnums$ = createEffect(() =>
    this.actions$.pipe(
      ofType(enumActions.fetchEnums),
      switchMap(() => this.constantsService.getEnums().pipe(
          map((enums) => enumActions.fetchEnumsSuccess({ enums })),
          catchError(() => of(enumActions.fetchEnumsError()))
      )),
    ),
  );
}
