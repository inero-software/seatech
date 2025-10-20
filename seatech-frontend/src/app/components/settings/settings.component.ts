import { Component, inject, signal, ViewChild } from '@angular/core';
import { ButtonModule } from 'primeng/button';
import { ContactUsComponent } from './contact-us/contact-us.component';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { KeycloakProfile } from 'keycloak-js';
import { AuthService } from '../../services/auth.service';
import { LangChoiceComponent } from './lang-choice/lang-choice.component';
import { OverlayPanel, OverlayPanelModule } from 'primeng/overlaypanel';
import {
  ReactiveFormsModule,
  FormBuilder,
  FormGroup,
  Validators,
} from '@angular/forms'; // Import ReactiveFormsModule, FormBuilder, FormGroup
import { AccountService } from '../../services/account.service';
import { catchError, finalize, tap } from 'rxjs';
import { MessageService } from 'primeng/api';
import { FloatLabelModule } from 'primeng/floatlabel';
import { InputTextModule } from 'primeng/inputtext';
import { KeycloakService } from 'keycloak-angular';

const AVAILABLE_MANUAL_LOCALES = ['en', 'pl'];
const FALLBACK_MANUAL_LOCALE = 'en';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [
    LangChoiceComponent,
    ContactUsComponent,
    TranslocoDirective,
    ButtonModule,
    OverlayPanelModule,
    ReactiveFormsModule,
    FloatLabelModule,
    InputTextModule,
  ],
  templateUrl: './settings.component.html',
  styleUrls: ['./settings.component.scss'],
})
export class SettingsComponent {
  @ViewChild('settingsPanel') settingsPanel: OverlayPanel | undefined;
  authService: AuthService = inject(AuthService);
  accountService: AccountService = inject(AccountService);
  translocoService: TranslocoService = inject(TranslocoService);
  messageService = inject(MessageService);
  fb: FormBuilder = inject(FormBuilder);
  keycloakService = inject(KeycloakService);

  user: KeycloakProfile | undefined = undefined;
  loading = signal<boolean>(false);

  form: FormGroup = this.fb.group({
    firstName: ['', [Validators.required]],
    lastName: ['', [Validators.required]],
  });

  constructor() {
    this.authService.getUserProfile().then((user: KeycloakProfile) => {
      this.user = user;
      this.initForm(user);
    });
  }

  toggle($event: MouseEvent) {
    this.settingsPanel?.toggle($event);
  }

  updateUserProfile() {
    if (this.user) {
      const updatedUser = {
        ...this.user,
        ...this.form.value,
      };
      this.loading.set(true);
      this.accountService
        .updateUserProfile(updatedUser)
        .pipe(
          tap(() => this.onSuccess()),
          catchError(async () => this.onError()),
          finalize(() => this.loading.set(false))
        )
        .subscribe();
    }
  }

  private initForm(user: KeycloakProfile) {
    this.form.patchValue({
      firstName: user.firstName,
      lastName: user.lastName,
    });
  }

  private onSuccess() {
    this.messageService.add({
      severity: 'success',
      summary: this.translocoService.translate('success'),
      detail: this.translocoService.translate('settings.profile.success'),
    });
  }

  private onError() {
    this.messageService.add({
      severity: 'error',
      summary: this.translocoService.translate('error'),
      detail: this.translocoService.translate('settings.profile.error'),
    });
  }

  userManualPath() {
    let locale = this.translocoService.getActiveLang();
    if (!AVAILABLE_MANUAL_LOCALES.includes(locale)) {
      locale = FALLBACK_MANUAL_LOCALE;
    }

    return `assets/manual/user-manual-${locale}.pdf`;
  }

  async changePassword() {
    await this.keycloakService.login({
      action: 'UPDATE_PASSWORD',
    });
  }
}
