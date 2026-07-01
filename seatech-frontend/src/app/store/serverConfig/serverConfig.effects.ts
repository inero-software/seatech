import { inject, Injectable } from '@angular/core';
import * as serverConfigActions from './serverConfig.actions';
import { catchError, map, switchMap } from 'rxjs/operators';
import { of } from 'rxjs';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { ConstantsService } from '../../services/constants.service';

@Injectable()
export class ServerConfigEffects {
  private constantsService = inject(ConstantsService);
  private actions$ = inject(Actions);

  fetchServerConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(serverConfigActions.fetchServerConfig),
      switchMap(() => this.constantsService.getInfo().pipe(
          map((serverConfig) => serverConfigActions.fetchServerConfigSuccess({ serverConfig })),
          catchError(() => of(serverConfigActions.fetchServerConfigError()))
      )),
    ),
  );
}
