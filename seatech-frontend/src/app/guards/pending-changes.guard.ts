import { CanDeactivate } from '@angular/router';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { TranslocoService } from '@jsverse/transloco';

export interface ComponentCanDeactivate {
  canDeactivate: () => boolean | Observable<boolean>;
}

@Injectable()
export class PendingChangesGuard implements CanDeactivate<ComponentCanDeactivate> {
  private translocoService = inject(TranslocoService);

  canDeactivate(component: ComponentCanDeactivate): boolean | Observable<boolean> {
    return component.canDeactivate()
      ? true
      : confirm(this.translocoService.translate('unsavedChangesWarning'));
  }
}