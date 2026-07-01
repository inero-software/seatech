import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest,
} from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { MessageService } from 'primeng/api';
import { Observable, throwError, timer } from 'rxjs';
import { finalize, mergeMap, retryWhen, tap } from 'rxjs/operators';

export interface RetryConfig {
  initialDelay: number;
  maxDelay: number;
  backoffMultiplier: number;
}

const DEFAULT_RETRY_CONFIG: RetryConfig = {
  initialDelay: 1000,
  maxDelay: 10000,
  backoffMultiplier: 2
};

@Injectable()
export class RetryInterceptor implements HttpInterceptor {
  private messageService = inject(MessageService);
  private translocoService = inject(TranslocoService);
  private activeRetries = new Map<string, number>();
  
  // Global flags to show notifications only once across all requests
  private hasShownWarning = false;
  private hasShownSuccess = false;
  private hasShownError = false;
  
  private successCheckTimer: any = null;

  constructor() {}

  intercept(
    request: HttpRequest<any>,
    next: HttpHandler
  ): Observable<HttpEvent<any>> {
    const requestKey = `${request.method}-${request.url}`;
    
    return next.handle(request).pipe(
      tap({
        next: () => {
          // Request succeeded, clear retry state
          if (this.activeRetries.has(requestKey)) {
            this.activeRetries.delete(requestKey);
            
            // Clear any existing timer
            if (this.successCheckTimer) {
              clearTimeout(this.successCheckTimer);
              this.successCheckTimer = null;
            }
            
            // Wait a bit to see if all requests have finished successfully
            // Only show success message if we were retrying and all retries have cleared
            if (this.hasShownWarning) {
              this.successCheckTimer = setTimeout(() => {
                if (this.activeRetries.size === 0 && !this.hasShownSuccess && this.hasShownWarning) {
                  this.hasShownSuccess = true;
                  this.hasShownWarning = false;
                  this.hasShownError = false;
                  
                  // Clear all existing messages (removes sticky warning/error)
                  this.messageService.clear();
                  
                  this.messageService.add({
                    severity: 'success',
                    summary: this.translocoService.translate('connectionRestored'),
                    detail: this.translocoService.translate('connectionRestoredDetail'),
                    life: 3000
                  });
                }
                this.successCheckTimer = null;
              }, 500);
            }
          }
        }
      }),
      retryWhen(errors =>
        errors.pipe(
          mergeMap((error, index) => {
            const retryAttempt = index + 1;

            // Only retry on network errors, 5xx server errors, and timeouts
            // Don't retry on 500 errors that are definitive server errors
            // Don't retry on 4xx client errors (bad request, unauthorized, etc.)
            if (error instanceof HttpErrorResponse) {
              const shouldRetry = !error.status || error.status > 500 || error.status === 0;
              
              if (!shouldRetry) {
                return throwError(() => error);
              }
            }

            this.activeRetries.set(requestKey, retryAttempt);
            
            if (retryAttempt === 1 && !this.hasShownWarning) {
              this.hasShownWarning = true;
              this.hasShownSuccess = false;
              this.hasShownError = false;
              
              this.messageService.add({
                severity: 'warn',
                summary: this.translocoService.translate('connectionIssue'),
                detail: this.translocoService.translate('retryingConnection'),
                sticky: true,
                closable: false
              });
            }

            // Calculate delay with exponential backoff
            const delay = Math.min(
              DEFAULT_RETRY_CONFIG.initialDelay * Math.pow(DEFAULT_RETRY_CONFIG.backoffMultiplier, index),
              DEFAULT_RETRY_CONFIG.maxDelay
            );

            return timer(delay);
          })
        )
      ),
      finalize(() => {
        // Clean up on completion or error
        if (this.activeRetries.has(requestKey)) {
          this.activeRetries.delete(requestKey);
        }
      })
    );
  }
}
