import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ConfirmationService, MessageService } from 'primeng/api';
import { CalendarModule } from 'primeng/calendar';
import { InputNumberModule } from 'primeng/inputnumber';
import { AdminApiService } from '../../../services/admin-api.service';
import { translate, TranslocoDirective } from '@jsverse/transloco';
import { InputTextModule } from 'primeng/inputtext';
import { isImoValid } from '../../../validators/noa-validators';
import { DropdownModule } from 'primeng/dropdown';
import { getErrorMessage } from '../../../utils/validation-utils';

@Component({
  selector: 'app-noas',
  standalone: true,
  imports: [CalendarModule, InputNumberModule, FormsModule, TranslocoDirective, InputTextModule, DropdownModule],
  templateUrl: './noas.component.html',
  styleUrl: './noas.component.scss'
})
export class NoasComponent {
  private messageService = inject(MessageService);
  private confirmationService = inject(ConfirmationService);
  private adminService = inject(AdminApiService);

  dateFrom: Date = new Date(new Date().setDate(new Date().getDate() - 30));
  dateTo: Date = new Date();
  count: number = 50;

  dateAIS: Date = new Date();
  imo = '';
  aisEventType = 'ARRIVAL';

  isGenerating = false;
  isDeleting = false;
  isSimulating = false;

  onDeleteNoas() {
    this.confirmationService.confirm({
      header: translate('admin.noas.delete'),
      message: translate('admin.noas.deleteConfirmation'),
      accept: () => {
        this.deleteNoas();
      },
      acceptLabel: translate('yes'),
      rejectLabel: translate('no')
    });
  }

  private deleteNoas() {
    this.isDeleting = true;
    this.adminService.deleteAllNoas().subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: translate('admin.noas.deleteSuccess') });
        this.isDeleting = false;
      },
      error: (err: any) => {
        this.messageService.add({ severity: 'error', summary: translate('admin.noas.deleteError'), detail: getErrorMessage(err) });
        this.isDeleting = false;
      }
    });
  }

  onGenerateNoas() {
    if (!this.dateFrom || !this.dateTo) return;

    this.confirmationService.confirm({
      header: translate('admin.noas.generate'),
      message: translate('admin.noas.generateConfirmation'),
      accept: () => {
        this.generateNoas();
      },
      acceptLabel: translate('yes'),
      rejectLabel: translate('no')
    });
  }

  private generateNoas() {
    if (!this.dateFrom || !this.dateTo) return;

    this.isGenerating = true;
    this.adminService.generateNoas(this.dateFrom, this.dateTo, this.count).subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: translate('admin.noas.generateSuccess') });
        this.isGenerating = false;
      },
      error: (err: any) => {
        this.messageService.add({ severity: 'error', summary: translate('admin.noas.generateError'), detail: getErrorMessage(err) });
        this.isGenerating = false;
      }
    });
  }

  imoInvalid() {
    return !isImoValid(this.imo);
  }

  onSimulateAISEvent() {
    if (this.imoInvalid()) return;
    if (this.aisEventType !== 'ARRIVAL' && this.aisEventType !== 'DEPARTURE') return;

    this.isSimulating = true;

    this.confirmationService.confirm({
      header: translate('admin.noas.simulate'),
      message: translate('admin.noas.simulateConfirmation'),
      accept: () => {
        this.simulateNoas();
      },
      acceptLabel: translate('yes'),
      rejectLabel: translate('no')
    });
  }

  private simulateNoas() {
    if (this.imoInvalid()) return;
    if (this.aisEventType !== 'ARRIVAL' && this.aisEventType !== 'DEPARTURE') return;

    this.adminService.simulateAisEvent(this.imo, this.aisEventType, this.dateAIS).subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: translate('admin.noas.simulateSuccess') });
        this.isSimulating = false;
      },
      error: (err: any) => {
        this.messageService.add({ severity: 'error', summary: translate('admin.noas.simulateError'), detail: getErrorMessage(err) });
        this.isSimulating = false;
      }
    });
  }
}
