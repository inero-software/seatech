import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { KeycloakService } from 'keycloak-angular';
import { setUserLocale, getUserLocaleFromToken, mapTokenToKeycloakUser } from '../utils/keycloak-utils';
import { KeycloakProfile } from 'keycloak-js';
import { Observable, of } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AccountService {
  keycloakService: KeycloakService = inject(KeycloakService);
  private httpClient = inject(HttpClient);

  getUserLocale(): string | null {
    const token = this.keycloakService.getKeycloakInstance().tokenParsed;
    return getUserLocaleFromToken(token);
  }

  setUserLocale(locale: string): Observable<any> {
    const token = this.keycloakService.getKeycloakInstance().tokenParsed;
    const user = mapTokenToKeycloakUser(token);
    if (!user) {
      return of(null);
    }
    setUserLocale(user, locale);
    return this.updateUserProfile(user);
  }

  updateUserProfile(user: KeycloakProfile): Observable<any> {
    return this.httpClient.put('/api/account', user);
  }
}
