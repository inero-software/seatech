import { Component, inject, OnInit } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { KeycloakService } from 'keycloak-angular';
import { ButtonModule } from 'primeng/button';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ButtonModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent implements OnInit {
  private keycloakService: KeycloakService = inject(KeycloakService);
  private translocoService = inject(TranslocoService);

  async ngOnInit(): Promise<void> {
    await this.keycloakService.login({redirectUri: window.location.origin + '/arrivals', locale: this.translocoService.getActiveLang()});
  }
}
