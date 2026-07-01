import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest,
} from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { KeycloakService } from 'keycloak-angular';
import { MessageService } from 'primeng/api';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

/**
 * Interceptor handling authentication errors (401/403) and logging out the user.
 * 
 * Why custom implementation instead of keycloak-angular built-in mechanism?
 * - keycloak-angular 16.x (current version) doesn't have `withAutoRefreshToken` feature
 *   with `onInactivityTimeout: 'logout'` option
 * - This feature is available starting from keycloak-angular 19.x which requires Angular 19
 * - Current project uses Angular 18, and there's no keycloak-angular version 17 or 18
 *   (versioning jumps from 16.1.0 to 19.0.0)
 * 
 * 
 * TODO: After upgrading to Angular 19+, consider migrating to keycloak-angular 19+
 *       and using `provideKeycloak` with `withAutoRefreshToken({ onInactivityTimeout: 'logout' })`
 *       See: https://github.com/mauriciovigolo/keycloak-angular#keycloak-angular-features
 */
@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  private keycloakService = inject(KeycloakService);
  private messageService = inject(MessageService);
  private translocoService = inject(TranslocoService);
  private isLoggingOut = false;

  intercept(
    request: HttpRequest<any>,
    next: HttpHandler
  ): Observable<HttpEvent<any>> {
    return next.handle(request).pipe(
      catchError((error: HttpErrorResponse) => {
        // Handle 401 Unauthorized and 403 Forbidden errors
        // This means the refresh token has expired and the user needs to be logged out
        if ((error.status === 401 || error.status === 403) && !this.isLoggingOut) {
          this.isLoggingOut = true;
          
          // Show session expired notification
          this.messageService.add({
            severity: 'warn',
            summary: this.translocoService.translate('sessionExpired'),
            detail: this.translocoService.translate('sessionExpiredDetail'),
            life: 3000
          });

          // Delay logout to allow user to see the notification
          setTimeout(() => {
            this.keycloakService.logout(window.location.origin + '/login');
          }, 2000);
        }
        return throwError(() => error);
      })
    );
  }
}
