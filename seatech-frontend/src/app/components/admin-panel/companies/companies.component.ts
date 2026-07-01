import { Component, inject, input, output } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { InputNumberModule } from 'primeng/inputnumber';
import { CompanyApiService } from '../../../services/company-api.service';
import { CompanyDTO } from '../../../models/company-model';
import { TableModule } from 'primeng/table';
import { InputTextModule } from 'primeng/inputtext';
import { finalize } from 'rxjs';
import { translate, TranslocoDirective, TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { DialogModule } from 'primeng/dialog';
import { getErrorMessage } from '../../../utils/validation-utils';

@Component({
  selector: 'app-companies',
  standalone: true,
  imports: [ButtonModule, InputNumberModule, FormsModule, TableModule, InputTextModule, TranslocoDirective, DialogModule, TranslocoPipe, ReactiveFormsModule],
  templateUrl: './companies.component.html',
  styleUrl: './companies.component.scss'
})
export class CompaniesComponent {
  private companyService = inject(CompanyApiService);
  private messageService = inject(MessageService);
  private confirmationService = inject(ConfirmationService);
  private translocoService = inject(TranslocoService);
  private fb = inject(FormBuilder);

  companies = input.required<CompanyDTO[]>();
  companiesChange = output<CompanyDTO[]>();
  loading = true;

  form = this.fb.group({
    name: ['', [Validators.required]],
    email: ['']
  });
  creatingNewCompany = false;
  editingCompany: CompanyDTO | null = null;

  ngOnInit() {
    this.loadCompanies();
  }

  private loadCompanies() {
    this.loading = true;
    this.companyService.listCompanies().pipe(
      finalize(() => this.loading = false)
    ).subscribe({
      next: (companies) => {
        this.companiesChange.emit(companies as CompanyDTO[]);
      },
      error: (err) => {
        this.messageService.add({ severity: 'error', summary: this.translocoService.translate('admin.companies.cantLoad'), detail: getErrorMessage(err) });
      }
    });
  }

  onDeleteCompany(company: CompanyDTO) {
    this.confirmationService.confirm({
      header: translate('admin.companies.delete'),
      message: translate('admin.companies.deleteConfirmation', { name: company.name }),
      accept: () => {
        this.deleteCompany(company.bid);
      },
      acceptLabel: translate('yes'),
      rejectLabel: translate('no')
    });
  }

  private deleteCompany(bid: string) {
    this.loading = true;
    this.companyService.deleteCompany(bid).pipe(
      finalize(() => this.loading = false)
    ).subscribe({
      next: () => {
        this.loadCompanies();
        this.messageService.add({ severity: 'success', summary: translate('admin.companies.deleteSuccess') });
      },
      error: (err) => {
        this.messageService.add({ severity: 'error', summary: translate('admin.companies.deleteError'), detail: getErrorMessage(err) });
      }
    });
  }

  showAddModal() {
    this.creatingNewCompany = true;
    this.editingCompany = null;
    this.form.reset();
  }

  showEditModal(company: CompanyDTO) {
    this.creatingNewCompany = false;
    this.editingCompany = company;
    this.form.setValue({
      name: company.name,
      email: company.emailAddress || ''
    });
  }

  cancelModal() {
    this.creatingNewCompany = false;
    this.editingCompany = null;
  }

  submitModal() {
    if (this.form.invalid) return;

    if (this.creatingNewCompany) {
      this.addCompany();
    } else if (this.editingCompany) {
      this.updateCompany();
    }
  }

  private updateCompany() {
    this.loading = true;

    let dto: CompanyDTO = {
      bid: this.editingCompany!.bid,
      name: this.form.get("name")?.value as string,
      emailAddress: this.form.get("email")?.value || null
    }

    this.companyService.updateCompany(dto).subscribe({
      next: () => {
        this.loadCompanies();
        this.cancelModal();
        this.messageService.add({ severity: 'success', summary: translate('admin.companies.updateSuccess') });
      },
      error: (err) => {
        this.loading = false;
        this.messageService.add({ severity: 'error', summary: translate('admin.companies.updateError'), detail: getErrorMessage(err) });
      }
    });
  }

  private addCompany() {
    this.loading = true;
    this.companyService.addCompany(this.form.get("name")?.value as string, this.form.get("email")?.value || null).subscribe({
      next: () => {
        this.loadCompanies();
        this.cancelModal();
        this.messageService.add({ severity: 'success', summary: translate('admin.companies.addSuccess') });
      },
      error: (err) => {
        this.loading = false;
        this.messageService.add({ severity: 'error', summary: translate('admin.companies.addError'), detail: getErrorMessage(err) });
      }
    });
  }
}
