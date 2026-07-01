import { Component, inject, Input, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective, TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { DialogModule } from 'primeng/dialog';
import { ListboxModule } from 'primeng/listbox';
import { UserDTO } from '../../../models/user.model';
import { UserApiService } from '../../../services/user-api.service';
import { finalize, tap } from 'rxjs';
import { MessageService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { NoaDTO } from '../models/form-models';
import { NgIf } from '@angular/common';
import { NoaApiService } from '../../../services/noa-api.service';
import { getErrorMessage } from '../../../utils/validation-utils';

@Component({
  selector: 'app-assign-issuer-dialog',
  standalone: true,
  imports: [DialogModule, TranslocoDirective, TranslocoPipe, FormsModule, ListboxModule, ButtonModule, NgIf],
  templateUrl: './assign-issuer-dialog.component.html',
  styleUrl: './assign-issuer-dialog.component.scss'
})
export class AssignIssuerDialogComponent {
  @Input() visible: boolean = false;
  noa = input<NoaDTO>();
  selectedEntryIndex = input<number>();
  onHide = output<void>();
  onAssigned = output<void>();

  private userService = inject(UserApiService);
  private noaService = inject(NoaApiService);
  private messageService = inject(MessageService);
  private translocoService = inject(TranslocoService);

  users = signal<UserDTO[]>([]);
  loading = signal(true);
  selectedUser = signal<UserDTO | null>(null);

  initialize() {
    this.loadUsers();
  }

  private loadUsers() {
    this.loading.set(true);
    this.userService.listPotentialIssuers().pipe(
      tap((users) => this.users.set(users as UserDTO[])),
      finalize(() => this.loading.set(false))
    ).subscribe({
      error: (e: any) => this.showError('loadError', e)
    });
  }

  private showError(messageKey: string, e: any = null) {
    this.messageService.add({ 
      severity: 'error', 
      summary: this.translocoService.translate('noa.assignIssuerDialog.' + messageKey), 
      detail: getErrorMessage(e) 
    });
  }


  hideDialog() {
    this.onHide.emit();
    this.selectedUser.set(null);
  }

  userRoles(user: UserDTO) {
    return user.roles
      .map(role => this.translocoService.translate('roles.' + role))
      .join(', ');
  }

  assignIssuer() {
    if (!this.noa() || !this.selectedUser()) {
      return;
    }

    this.loading.set(true);
    if (this.noa()!.entries.length < this.selectedEntryIndex()! + 1)
      return;
    let entry = this.noa()!.entries[this.selectedEntryIndex()!];
    this.noaService.assignIssuer(this.noa()!.bid!, this.selectedUser()!.bid, entry.bid!)
      .pipe(
        finalize(() => this.loading.set(false))
      )
      .subscribe({
        next: () => this.onAssigned.emit(),
        error: (e: any) => this.showError('assignError', e),
      });
  }
}
