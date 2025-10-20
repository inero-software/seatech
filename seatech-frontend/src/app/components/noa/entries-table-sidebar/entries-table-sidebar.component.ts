import { Component, inject, input, output } from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { SidebarModule } from 'primeng/sidebar';
import { TableModule, TableRowSelectEvent } from 'primeng/table';
import { EntryDTO, NoaDTO } from '../models/form-models';
import { DatePipe, NgIf } from '@angular/common';
import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';
import { validDate } from '../../../utils/date-utils';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { ConfirmationService } from 'primeng/api';
import { TooltipModule } from 'primeng/tooltip';
import { NoaState } from "../../../models/noa.model";
import { AuthService } from "../../../services/auth.service";

@Component({
  selector: 'app-entries-table-sidebar',
  standalone: true,
  imports: [SidebarModule, TableModule, TranslocoDirective, DatePipe, ButtonModule, CardModule, ConfirmDialogModule, TooltipModule, NgIf],
  templateUrl: './entries-table-sidebar.component.html',
  styleUrl: './entries-table-sidebar.component.scss'
})
export class EntriesTableSidebarComponent {
  private confirmationService = inject(ConfirmationService);
  private translocoService = inject(TranslocoService);
  private authService = inject(AuthService);

  visible = input.required<boolean>();
  visibleChange = output<boolean>();
  currentNoa = input.required<NoaDTO>();
  selectedEntry = input.required<EntryDTO>();
  auxEntryData = input.required<{unchanged: boolean}[]>();
  selectEntry = output<EntryDTO>();
  addEntry = output<void>();
  verifyEntry = output<EntryDTO>();

  overlappingIndices: Set<number> = new Set<number>();

  select(event: TableRowSelectEvent) {
    if (event.data) {
      this.visibleChange.emit(false);
      this.selectEntry.emit(event.data as EntryDTO);
    }
  }

  canVerifyEntry(entry: EntryDTO): boolean {
    return (entry.state === NoaState.NOTICED_ABT_DEPARTURE) && this.authService.isPortCoordinator();
  }

  entriesOverlap() {
    let entries = this.currentNoa().entries
        .filter(entry => entry.eta && entry.etd)
        .map((entry, i) => ({
          entry,
          originalIndex: i
        }));
    entries.sort((a, b) => new Date(a.entry.eta).getTime() - new Date(b.entry.eta).getTime());

    let result = false;
    this.overlappingIndices.clear();
    for (let i = 0; i < entries.length - 1; i++) {
        let current = entries[i];

        for (let j = i + 1; j < entries.length; j++) {
            let next = entries[j];

            if (new Date(next.entry.eta).getTime() < new Date(current.entry.etd).getTime()) {
              this.overlappingIndices.add(current.originalIndex);
              this.overlappingIndices.add(next.originalIndex);
              result = true;
            }
            else {
              break;
            }
        }
    }

    return result;
  }

  confirmVerifyEntry(entry: EntryDTO) {
    this.confirmationService.confirm({
      header: this.translocoService.translate('noa.entriesSidebar.verifyEntryConfirmationHeader'),
      message: this.translocoService.translate('noa.entriesSidebar.verifyEntryConfirmationBody', { berthNo: entry.berthNumber }),
      acceptIcon:"none",
      rejectIcon:"none",
      rejectButtonStyleClass:"p-button-text",
      accept: () => {
          this.verifyEntry.emit(entry);
      },
      reject: () => {},
    });
  }

  isNoaCreator(): boolean {
    return this.authService.isNoaCreator();
  }

  shouldDisplayTime = validDate;
}
