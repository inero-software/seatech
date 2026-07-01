import {
  HTTP_INTERCEPTORS,
  HttpClient,
  provideHttpClient,
  withInterceptorsFromDi,
} from '@angular/common/http';
import { APP_INITIALIZER, importProvidersFrom, Provider } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { ActivatedRouteSnapshot, BaseRouteReuseStrategy, provideRouter, RouteReuseStrategy, withRouterConfig } from '@angular/router';
import Clarity from '@microsoft/clarity';
import { provideEffects } from '@ngrx/effects';
import { provideStore } from '@ngrx/store';
import { TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { TranslateHttpLoader } from '@ngx-translate/http-loader';
import { KeycloakBearerInterceptor, KeycloakService } from 'keycloak-angular';
import { MessageService } from 'primeng/api';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';
import { PendingChangesGuard } from './app/guards/pending-changes.guard';
import { AuthInterceptor } from './app/interceptors/auth.interceptor';
import { LangInterceptor } from './app/interceptors/lang.interceptor';
import { RetryInterceptor } from './app/interceptors/retry.interceptor';
import { LocalizedDatePipe } from './app/pipes/LocalizedDatePipe';
import { appReducer } from './app/store/app.reducer';
import { EnumEffects } from './app/store/enums/enum.effects';
import { ServerConfigEffects } from './app/store/serverConfig/serverConfig.effects';
import { QuaysEffects } from './app/store/quays/quays.effects';
import { TranslocoRootModule } from './app/transloco-root.module';
import { registerCommonAngularLocales } from './app/utils/locale-utils';
import { environment } from './environments/environment';

if (environment.production) {
  Clarity.init(environment.clarityProjectId);
}

class AppRouteReuseStrategy extends BaseRouteReuseStrategy {
  override shouldReuseRoute(future: ActivatedRouteSnapshot, curr: ActivatedRouteSnapshot): boolean {
    return future.data["refreshComponent"] ? false : future.routeConfig === curr.routeConfig;
  }
}

function initializeKeycloak(keycloak: KeycloakService) {
  return () =>
    keycloak.init({
      config: {
        url: environment.keycloakUrl,
        realm: environment.keycloakRealm || 'seatech',
        clientId: 'seatech-frontend',
      },
      initOptions: {
        checkLoginIframe: false,
      },
      enableBearerInterceptor: true,
      bearerPrefix: 'Bearer',
    });
}

// Provider for Keycloak Bearer Interceptor
const KeycloakBearerInterceptorProvider: Provider = {
  provide: HTTP_INTERCEPTORS,
  useClass: KeycloakBearerInterceptor,
  multi: true,
};

// Provider for Language Interceptor
const LangInterceptorProvider: Provider = {
  provide: HTTP_INTERCEPTORS,
  useClass: LangInterceptor,
  multi: true,
};

// Provider for Retry Interceptor
const RetryInterceptorProvider: Provider = {
  provide: HTTP_INTERCEPTORS,
  useClass: RetryInterceptor,
  multi: true,
};

// Provider for Auth Interceptor
const AuthInterceptorProvider: Provider = {
  provide: HTTP_INTERCEPTORS,
  useClass: AuthInterceptor,
  multi: true,
};

// Provider for Keycloak Initialization
const KeycloakInitializerProvider: Provider = {
  provide: APP_INITIALIZER,
  useFactory: initializeKeycloak,
  multi: true,
  deps: [KeycloakService],
};

const httpLoaderFactory: (http: HttpClient) => TranslateHttpLoader = (
  http: HttpClient,
) => new TranslateHttpLoader(http, './assets/i18n/primeng/', '.json');

registerCommonAngularLocales();

bootstrapApplication(AppComponent, {
  providers: [
    provideHttpClient(withInterceptorsFromDi()),
    KeycloakInitializerProvider,
    KeycloakBearerInterceptorProvider,
    AuthInterceptorProvider,
    RetryInterceptorProvider,
    LangInterceptorProvider,
    KeycloakService,
    provideRouter(routes, withRouterConfig({ onSameUrlNavigation: 'reload' })),
    { provide: RouteReuseStrategy, useClass: AppRouteReuseStrategy },
    provideAnimationsAsync(),
    MessageService,
    PendingChangesGuard,

    importProvidersFrom(TranslocoRootModule, [
      TranslateModule.forRoot({
        loader: {
          provide: TranslateLoader,
          useFactory: httpLoaderFactory,
          deps: [HttpClient],
        },
      }),
    ]),
    LocalizedDatePipe,
    provideStore(appReducer),
    provideEffects([ServerConfigEffects, EnumEffects, QuaysEffects]),
  ],
}).catch((err) => console.error(err));
