import { Component, inject, Input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { KeycloakProfile } from 'keycloak-js';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { FloatLabelModule } from 'primeng/floatlabel';
import { InputTextModule } from 'primeng/inputtext';
import { ContactUsService } from '../../../services/contact-us.service';
import { ContactUsRequest } from '../../../models/contact-us-request.model';
import { catchError, finalize, tap } from 'rxjs';
import { MessageService } from 'primeng/api';
import { TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { getErrorMessage } from '../../../utils/validation-utils';

@Component({
  selector: 'app-contact-us',
  standalone: true,
  imports: [
    DialogModule,
    InputTextareaModule,
    ButtonModule,
    ReactiveFormsModule,
    FloatLabelModule,
    InputTextModule,
    TranslocoPipe,
  ],
  templateUrl: './contact-us.component.html',
  styleUrls: ['./contact-us.component.scss'],
})
export class ContactUsComponent {
  @Input() user: KeycloakProfile | undefined;
  visible = signal<boolean>(false);
  loading = signal<boolean>(false);

  private fb = inject(FormBuilder);
  private contactUsService = inject(ContactUsService);
  private messageService = inject(MessageService);
  private translocoService = inject(TranslocoService);

  form = this.fb.group({
    name: [''],
    email: ['', [Validators.email]],
    message: ['', [Validators.required]],
  });

  get fc() {
    return this.form.controls;
  }

  show() {
    this.initializeForm();
    this.visible.set(true);
  }

  hide() {
    this.visible.set(false);
  }

  initializeForm() {
    this.applyValidators();
    this.form.reset();
    this.form.patchValue({
      name: this.user?.firstName,
      email: this.user?.email,
    });
  }

  send() {
    if (this.form.invalid) {
      return;
    }

    this.loading.set(true);
    this.contactUsService
      .contactUs(this.buildContactRequest())
      .pipe(
        tap(() => this.onSuccess()),
        catchError(async (e) => this.onError(e)),
        finalize(() => {
          this.loading.set(false);
          this.hide();
        })
      )
      .subscribe();
  }

  private onSuccess() {
    this.messageService.add({
      severity: 'success',
      summary: this.translocoService.translate('success'),
      detail: this.translocoService.translate('settings.contactUs.success'),
    });
  }

  private onError(e: any = null) {
    this.messageService.add({
      severity: 'error',
      summary: this.translocoService.translate('settings.contactUs.error'),
      detail: getErrorMessage(e),
    });
  }

  private applyValidators() {
    if (!this.user) {
      this.form.controls.name.setValidators(Validators.required);
      this.form.controls.email.setValidators([
        Validators.required,
        Validators.email,
      ]);
    }
  }

  private buildContactRequest(): ContactUsRequest {
    const fv = this.form.value;
    return {
      name: fv.name!,
      email: fv.email!,
      message: fv.message!,
    };
  }
}
