import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { finalize, tap } from 'rxjs/operators';
import { MessageService } from 'primeng/api';
import {TranslocoDirective, TranslocoService} from '@jsverse/transloco';
import { isImoValid } from '../../../validators/noa-validators';
import { TableModule } from 'primeng/table';
import { IconFieldModule } from 'primeng/iconfield';
import { InputIconModule } from 'primeng/inputicon';
import { InputTextModule } from 'primeng/inputtext';
import { Button } from 'primeng/button';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { NgIf } from '@angular/common';
import { ImoListItem } from '../../../models/imolist-model';
import { DividerModule } from 'primeng/divider';
import { TooltipModule } from 'primeng/tooltip';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { getErrorMessage } from '../../../utils/validation-utils';

@Component({
  selector: 'app-imo-list',
  templateUrl: './imo-list.component.html',
  styleUrls: ['./imo-list.component.scss'],
  imports: [
    TableModule,
    IconFieldModule,
    InputIconModule,
    InputTextModule,
    Button,
    FormsModule,
    NgIf,
    TranslocoDirective,
    DividerModule,
    TooltipModule,
    InputTextareaModule,
    ReactiveFormsModule
  ],
  standalone: true
})
export class ImoListComponent implements OnInit {
  @Input() service: any;
  @Input() prefix = '';

  messageService = inject(MessageService);
  private translocoService = inject(TranslocoService);
  private fb = inject(FormBuilder);

  imos = signal<ImoListItem[]>([]);
  imoForm: FormGroup = this.fb.group({
    newImo: [''],
    newRemarks: ['']
  });
  loading = signal<boolean>(false);

  ngOnInit() {
    this.listImos();
  }

  deleteImo(imo: string) {
    this.loading.set(true);
    this.service.deleteImo(imo).pipe(finalize(() => this.loading.set(false))).subscribe({
      next: () => {
        this.listImos();
        this.messageService.add({ severity: 'success', summary: this.translate(`${this.prefix}.deleteSuccess`) });
      },
      error: (e: any) => this.messageService.add({ severity: 'error', summary: this.translate(`${this.prefix}.deleteError`), detail: getErrorMessage(e) })
    });
  }

  addImo() {
    if (this.buttonDisabled()) return;
    const imo = this.imoForm.get('newImo')?.value?.replace(/\D/g, '') || '';
    const remarks = this.imoForm.get('newRemarks')?.value || '';

    this.loading.set(true);
    this.service.addImo({ imo, remarks }).pipe(finalize(() => this.loading.set(false))).subscribe({
      next: () => {
        this.imoForm.reset();
        this.listImos();
        this.messageService.add({ severity: 'success', summary: this.translate(`${this.prefix}.addSuccess`) });
      },
      error: (e: any) => this.messageService.add({ severity: 'error', summary: this.translate(`${this.prefix}.addError`), detail: getErrorMessage(e) })
    });
  }

  buttonDisabled() {
    const imoValue = this.imoForm.get('newImo')?.value || '';
    return !isImoValid(imoValue) || this.loading() || this.imoAlreadyOnList();
  }

  imoAlreadyOnList() {
    const imoValue = this.imoForm.get('newImo')?.value || '';
    return this.imos().some(i => i.imo === imoValue);
  }

  listImos() {
    this.loading.set(true);
    this.service.listImos().pipe(
      tap((imos: ImoListItem[]) => this.imos.set(imos)),
      finalize(() => this.loading.set(false))
    ).subscribe({
      error: (e: any) => this.messageService.add({
        severity: 'error',
        summary: this.translate(`${this.prefix}.loadError`),
        detail: getErrorMessage(e)
      })
    });
  }

  private translate(key: string) {
    return this.translocoService.translate(key);
  }
}
