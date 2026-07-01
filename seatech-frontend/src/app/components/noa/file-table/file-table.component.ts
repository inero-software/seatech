import { Component, ElementRef, inject, input, OnDestroy, OnInit, output, ViewChild, viewChild } from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { FileUploadModule } from 'primeng/fileupload';
import { TableModule } from 'primeng/table';
import { DocumentDTO } from '../../../models/document.model';
import { DocumentApiService } from '../../../services/document-api.service';
import { MessageService } from 'primeng/api';
import { DatePipe } from '@angular/common';
import { InputTextModule } from 'primeng/inputtext';
import { FormsModule } from '@angular/forms';
import {FileSizePipe, NgxFilesizeModule} from 'ngx-filesize';
import { DocumentUploadSettings } from '../../../models/constants.model';
import { Store } from '@ngrx/store';
import { selectDocumentUploadSettings } from '../../../store/serverConfig/serverConfig.reducer';
import { ContextMenuModule } from "primeng/contextmenu";
import { TooltipModule } from 'primeng/tooltip';

@Component({
  selector: 'app-file-table',
  standalone: true,
  imports: [TableModule, FileUploadModule, TranslocoDirective, DatePipe, InputTextModule, FormsModule, NgxFilesizeModule, ContextMenuModule, TooltipModule],
  templateUrl: './file-table.component.html',
  styleUrl: './file-table.component.scss'
})
export class FileTableComponent implements OnInit, OnDestroy {
  private translocoService = inject(TranslocoService);
  private documentApiService = inject(DocumentApiService);
  private messageService = inject(MessageService);
  private store = inject(Store);
  private fileSizePipe = new FileSizePipe();

  private dropZoneElement: ElementRef<HTMLDivElement> | null = null;

  readonly = input.required<boolean>();
  documents = input.required<DocumentDTO[]>();
  documentsChange = output<DocumentDTO[]>();
  multipartUploads = input.required<File[]>();
  multipartUploadsChange = output<File[]>();

  documentUploadSettings: DocumentUploadSettings | null = null;

  @ViewChild('dropZone')
  set dropZoneLoaded(dropZoneRef: ElementRef<HTMLDivElement>) {
    if (this.readonly()) {
      return;
    }

    this.dropZoneElement = dropZoneRef;
    dropZoneRef.nativeElement.addEventListener('drop', this.dropHandler.bind(this));
    dropZoneRef.nativeElement.addEventListener('dragover', this.dragOverHandler.bind(this));
    dropZoneRef.nativeElement.addEventListener('dragleave', this.dragLeaveHandler.bind(this));
  }

  ngOnInit(): void {
    this.store.select(selectDocumentUploadSettings).subscribe(settings => this.documentUploadSettings = settings);
  }

  ngOnDestroy() {
    if (this.dropZoneElement) {
      this.dropZoneElement.nativeElement.removeEventListener('drop', this.dropHandler);
      this.dropZoneElement.nativeElement.removeEventListener('dragover', this.dragOverHandler);
      this.dropZoneElement.nativeElement.removeEventListener('dragleave', this.dragLeaveHandler);
    }
  }

  private dropHandler(e: DragEvent) {
    e.preventDefault();
    this.dropZoneElement?.nativeElement.classList.remove('active');
    if (e.dataTransfer && e.dataTransfer.files.length > 0) {
      this.addFiles(e.dataTransfer.files);
    }
  }

  private dragOverHandler(e: DragEvent) {e.preventDefault();
    if (e.dataTransfer) {
      e.dataTransfer.dropEffect = "copy";
      this.dropZoneElement?.nativeElement.classList.add('active');
    }
  }

  private dragLeaveHandler() {
    this.dropZoneElement?.nativeElement.classList.remove('active');
  }

  private validateFiles(files: File[]) {
    let errorSummary: string | null = null;
    let errorDetail: string | null = null;
    let validFiles: File[] = [];

    // Total file size
    let maxTotalSize = this.maxTotalFilesSizeBytes();
    let remoteTotalSize = this.documents().reduce((sum, doc) => sum + doc.size, 0);
    let localTotalSize = this.multipartUploads().reduce((sum, file) => sum + file.size, 0);
    let newFilesTotalSize = files.reduce((sum, file) => sum + file.size, 0);
    if (maxTotalSize != null && (remoteTotalSize + localTotalSize + newFilesTotalSize) > maxTotalSize) {
      errorSummary = this.translocoService.translate('noa.shipDetails.invalidTotalFileSizeMessageSummary');
      errorDetail = this.translocoService.translate('noa.shipDetails.invalidTotalFileSizeMessageDetail').replace('{0}', this.fileSizePipe.transform(maxTotalSize, {base: 2}) as string);
      return { errorSummary, errorDetail, validFiles };
    }

    // Individual file size and type
    let maxFileSize = this.maxFileSizeBytes();
    let acceptedExtensions = this.documentUploadSettings?.allowedDocumentExtensions || [];
    for (let file of files) {
      let extension = file.name.split('.').pop()?.toLowerCase() || '';
      
      if (maxFileSize != null && file.size > maxFileSize) {
        errorSummary = this.translocoService.translate('noa.shipDetails.invalidFileSizeMessageSummary').replace('{0}', file.name);
        errorDetail = this.translocoService.translate('noa.shipDetails.invalidFileSizeMessageDetail').replace('{0}', this.fileSizePipe.transform(maxFileSize, {base: 2}) as string);
        continue;
      }

      if (!acceptedExtensions.includes(extension)) {
        errorSummary = this.translocoService.translate('noa.shipDetails.invalidFileTypeMessageSummary').replace('{0}', file.name);
        errorDetail = this.translocoService.translate('noa.shipDetails.invalidFileTypeMessageDetail').replace('{0}', acceptedExtensions.map(ext => `.${ext}`).join(', '));
        continue;
      }

      validFiles.push(file);
    }

    return { errorSummary, errorDetail, validFiles };
  }

  addFiles(files: FileList | File[]) {
    files = Array.from(files);

    let {errorSummary, errorDetail, validFiles} = this.validateFiles(files);
    if (errorSummary && errorDetail) {
      this.messageService.add({
        severity: 'error',
        summary: errorSummary,
        detail: errorDetail,
      });
    }

    let newDocuments: DocumentDTO[] = [];
    validFiles.forEach((file, index) => {
      newDocuments.push({
        bid: null,
        multipartFileIndex: this.multipartUploads().length + index,
        uploadAt: '',
        uploader: '',
        description: '',
        size: file.size,
        originalFilename: file.name
      });
    });
    newDocuments = [...newDocuments, ...this.documents()];
    this.documentsChange.emit(newDocuments);
    
    let newFiles = [...this.multipartUploads(), ...validFiles];
    this.multipartUploadsChange.emit(newFiles);
  }

  removeDocument(index: number) {
    let newDocuments = [...this.documents()];
    let docToRemove = newDocuments.splice(index, 1)[0];
    
    if (docToRemove.multipartFileIndex == null) {
      // Already existing file - nothing more to do
      this.documentsChange.emit(newDocuments);
      return;
    }

    // File being uploaded - remove from uploads, update indices in other documents
    let newFiles = [...this.multipartUploads()];
    newFiles.splice(docToRemove.multipartFileIndex, 1);
    this.multipartUploadsChange.emit(newFiles);

    for (let doc of newDocuments) {
      if (doc.multipartFileIndex != null && doc.multipartFileIndex > docToRemove.multipartFileIndex) {
        doc.multipartFileIndex -= 1;
      }
    }
    this.documentsChange.emit(newDocuments);
  }

  downloadDocument(doc: DocumentDTO) {
    if (doc.multipartFileIndex != null) {
      // File being uploaded
      let file = this.multipartUploads()[doc.multipartFileIndex];
      let url = URL.createObjectURL(file);
      let link = document.createElement('a');
      link.href = url;
      link.download = file.name;
      link.click();
      URL.revokeObjectURL(url);
    }
    else if (doc.bid != null) {
      // Existing file - download from server
      this.documentApiService.downloadDocument(doc.bid).subscribe({
        next: response => {
          const url = URL.createObjectURL(response.body!);
          const link = document.createElement('a');
          link.href = url;
          link.download = doc.originalFilename;
          document.body.appendChild(link);
          link.click();
          document.body.removeChild(link);
          URL.revokeObjectURL(url);
        },
        error: err => {
          this.messageService.add({
            severity: 'error',
            summary: this.translocoService.translate('error'),
            detail: this.translocoService.translate('noa.shipDetails.documentDownloadError'),
          });
          console.error('Download error:', err);
        }
      });
    }
  }

  maxFileSizeBytes() {
    if (!this.documentUploadSettings || this.documentUploadSettings.maxDocumentSizeMb <= 0) {
      return null;
    }
    return this.documentUploadSettings.maxDocumentSizeMb * 1024 * 1024;
  }

  maxTotalFilesSizeBytes() {
    if (!this.documentUploadSettings || this.documentUploadSettings.maxTotalDocumentsSizeMb <= 0) {
      return null;
    }
    return this.documentUploadSettings.maxTotalDocumentsSizeMb * 1024 * 1024;
  }

  acceptedExtensions() {
    if (!this.documentUploadSettings || this.documentUploadSettings.allowedDocumentExtensions.length === 0) {
      return null;
    }
    return this.documentUploadSettings.allowedDocumentExtensions.map(ext => `.${ext}`).join(',');
  }
}
