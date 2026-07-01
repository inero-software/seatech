import {
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest,
} from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Observable } from 'rxjs';

@Injectable()
export class LangInterceptor implements HttpInterceptor {
  private translocoService = inject(TranslocoService);

  intercept(
    request: HttpRequest<any>,
    next: HttpHandler,
  ): Observable<HttpEvent<any>> {
    const activeLang = this.translocoService.getActiveLang()?.toLowerCase();

    if (!activeLang) {
      return next.handle(request);
    }

    const browserLangs = navigator.languages;

    if (!browserLangs || browserLangs.length === 0) {
      return next.handle(
        request.clone({ setHeaders: { 'Accept-Language': activeLang } }),
      );
    }

    const modifiedLangs = [activeLang, ...browserLangs.slice(1)]
      .map((lang, index) =>
        index === 0 ? lang : `${lang};q=${(1 - index * 0.1).toFixed(1)}`,
      )
      .join(',');

    const modifiedRequest = request.clone({
      setHeaders: { 'Accept-Language': modifiedLangs },
    });

    return next.handle(modifiedRequest);
  }
}
