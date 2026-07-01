import { NgFor } from '@angular/common';
import {
  Component,
  inject,
  input,
  OnInit,
  signal,
  WritableSignal,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  translate,
  TranslocoDirective,
  TranslocoPipe,
  TranslocoService,
} from '@jsverse/transloco';
import { Store } from '@ngrx/store';
import { KeycloakService } from 'keycloak-angular';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { MultiSelectModule } from 'primeng/multiselect';
import { TableModule } from 'primeng/table';
import { TooltipModule } from 'primeng/tooltip';
import { finalize, tap } from 'rxjs';
import { CompanyDTO } from '../../../models/company-model';
import { UserDTO } from '../../../models/user.model';
import { UserApiService } from '../../../services/user-api.service';
import { selectRole } from '../../../store/enums/enum.reducer';
import { getErrorMessage } from '../../../utils/validation-utils';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [
    TableModule,
    ButtonModule,
    TooltipModule,
    DialogModule,
    InputTextModule,
    ReactiveFormsModule,
    DropdownModule,
    MultiSelectModule,
    NgFor,
    TranslocoDirective,
    TranslocoPipe,
  ],
  templateUrl: './users.component.html',
  styleUrl: './users.component.scss',
})
export class UsersComponent implements OnInit {
  private userApiService = inject(UserApiService);
  private messageService = inject(MessageService);
  private confirmationService = inject(ConfirmationService);
  private fb = inject(FormBuilder);
  private kc = inject(KeycloakService);
  private translocoService = inject(TranslocoService); // Injecting the service initializes transloco before the component's ngOnInit, which allows translating text in ngOnInit
  private store = inject(Store);

  allRoles: string[] = [];

  companies = input.required<CompanyDTO[]>();

  users: WritableSignal<UserDTO[]> = signal([]);
  loading = true;

  cols = ['firstName', 'lastName', 'email', 'roles', 'companyName'];

  creatingNewUser = false;
  editingUser: UserDTO | null = null;

  form = this.fb.group({
    firstName: ['', [Validators.required]],
    lastName: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    company: '',
    roles: [[] as string[], [Validators.required]],
  });

  isSelf(user: UserDTO) {
    return this.kc.getKeycloakInstance().subject === user.bid;
  }

  ngOnInit() {
    this.loadUsers();
    this.store.select(selectRole).subscribe((roles) => (this.allRoles = roles));
  }

  private loadUsers() {
    this.userApiService
      .listUsers()
      .pipe(
        tap((users) => this.users.set(users as UserDTO[])),
        finalize(() => (this.loading = false)),
      )
      .subscribe({
        error: (e) =>
          this.messageService.add({
            severity: 'error',
            summary: this.translocoService.translate('admin.users.loadError'),
            detail: getErrorMessage(e),
          }),
      });
  }

  toggleUserEnabled(user: UserDTO) {
    this.loading = true;
    this.userApiService
      .enableUser(user.bid, !user.enabled)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: () => {
          user.enabled = !user.enabled;
          this.messageService.add({
            severity: 'success',
            summary: translate('success'),
            detail: translate('admin.users.updateSuccess'),
          });
        },
        error: (e: any) => {
          this.messageService.add({
            severity: 'error',
            summary: translate('admin.users.updateError'),
            detail: getErrorMessage(e),
          });
        },
      });
  }

  onEditUser(user: UserDTO) {
    this.editingUser = user;
    this.creatingNewUser = false;
    this.form.setValue({
      firstName: user.firstName,
      lastName: user.lastName,
      email: user.email,
      roles: [...user.roles],
      company: user.companyBid,
    });
    this.form.controls['email'].disable();
  }

  onAddNewUser() {
    this.editingUser = null;
    this.creatingNewUser = true;
    this.form.reset();
  }

  onDeleteUser(user: UserDTO) {
    this.confirmationService.confirm({
      header: translate('admin.users.delete'),
      message: translate('admin.users.deleteConfirmation', {
        firstName: user?.firstName,
        lastName: user?.lastName,
      }),
      accept: () => this.deleteUser(user.bid),
      acceptLabel: translate('yes'),
      rejectLabel: translate('no'),
    });
  }

  private deleteUser(bid: string) {
    this.loading = true;
    this.userApiService
      .deleteUser(bid)
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: () => {
          this.loadUsers();
          this.messageService.add({
            severity: 'success',
            summary: translate('success'),
            detail: translate('admin.users.deleteSuccess'),
          });
        },
        error: (e) => {
          this.messageService.add({
            severity: 'error',
            summary: translate('admin.users.deleteError'),
            detail: getErrorMessage(e),
          });
        },
      });
  }

  private formDataToUserDTO(): UserDTO {
    let fv = this.form.value;

    return {
      bid: '',
      companyName: '',
      firstName: fv.firstName!,
      lastName: fv.lastName!,
      username: fv.email!,
      email: fv.email!,
      roles: fv.roles!,
      companyBid: fv.company!,
      enabled: true,
    };
  }

  private createUser() {
    this.loading = true;

    this.userApiService
      .createUser(this.formDataToUserDTO())
      .pipe(finalize(() => (this.loading = false)))
      .subscribe({
        next: () => {
          this.messageService.add({
            severity: 'success',
            summary: translate('success'),
            detail: translate('admin.users.createSuccess'),
          });
          this.loadUsers();
        },
        error: (e) => {
          this.messageService.add({
            severity: 'error',
            summary: translate('admin.users.createError'),
            detail: getErrorMessage(e),
          });
        },
      });
  }

  private updateUser(user: UserDTO) {
    this.loading = true;

    this.userApiService
      .updateUser(user.bid, this.formDataToUserDTO())
      .pipe(
        finalize(() => {
          this.loading = false;
          this.loadUsers();
        }),
      )
      .subscribe({
        next: () => {
          this.messageService.add({
            severity: 'success',
            summary: translate('success'),
            detail: translate('admin.users.updateSuccess'),
          });
        },
        error: (e: any) => {
          this.messageService.add({
            severity: 'error',
            summary: translate('admin.users.updateError'),
            detail: getErrorMessage(e),
          });
        },
      });
  }

  submitModal() {
    this.form.controls['email'].enable();

    if (this.form.invalid) return;

    if (this.creatingNewUser) {
      this.createUser();
    } else if (this.editingUser) {
      this.updateUser(this.editingUser);
    }
    this.cancelModal();
  }

  cancelModal() {
    this.form.controls['email'].enable();

    this.editingUser = null;
    this.creatingNewUser = false;
  }

  prettyRoles(roles?: string[]) {
    if (!roles) roles = this.form.value.roles || [];
    return roles.map((r) => translate('roles.' + r)).join(', ');
  }
}
