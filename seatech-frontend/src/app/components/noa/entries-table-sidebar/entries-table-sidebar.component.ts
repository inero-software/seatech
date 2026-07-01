import { DatePipe, NgIf } from '@angular/common';
import { Component, inject, input, output } from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ConfirmationService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { CardModule } from 'primeng/card';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { SidebarModule } from 'primeng/sidebar';
import { TableModule, TableRowSelectEvent } from 'primeng/table';
import { TooltipModule } from 'primeng/tooltip';
import { CostCategory, CostTypeDTO } from "../../../models/cost-type.model";
import { NoaState } from "../../../models/noa.model";
import { Quay } from "../../../models/quay.model";
import { AuthService } from "../../../services/auth.service";
import { validDate } from '../../../utils/date-utils';
import { EntryDTO, NoaDTO } from '../models/form-models';
import { purposeOfCallToEnum, purposeOfCallToTranslation } from "../models/purpose-of-call";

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
  quays = input.required<Quay[]>();
  allCostTypes = input.required<CostTypeDTO[]>();
  selectEntry = output<EntryDTO>();
  addEntry = output<void>();
  verifyEntry = output<EntryDTO>();
  completeEntry = output<EntryDTO>();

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

  canCompleteEntry(entry: EntryDTO): boolean {
    return (entry.state === NoaState.VERIFIED) && this.authService.checkIfContainsRoles(['PORT_CONTROLLER']);
  }

  entriesOverlap() {
    let entries = this.currentNoa().entries
        .filter(entry => this.getArrivalDate(entry) && this.getDepartureDate(entry))
        .map((entry, i) => ({
          entry,
          originalIndex: i
        }));
    entries.sort((a, b) => new Date(this.getArrivalDate(a.entry)!).getTime() - new Date(this.getArrivalDate(b.entry)!).getTime());

    let result = false;
    this.overlappingIndices.clear();
    for (let i = 0; i < entries.length - 1; i++) {
        let current = entries[i];

        for (let j = i + 1; j < entries.length; j++) {
            let next = entries[j];

            if (new Date(this.getArrivalDate(next.entry)!).getTime() < new Date(this.getDepartureDate(current.entry)!).getTime()) {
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

  confirmCompleteEntry(entry: EntryDTO) {
    this.confirmationService.confirm({
      header: this.translocoService.translate('noa.entriesSidebar.completeEntryConfirmationHeader'),
      message: this.translocoService.translate('noa.entriesSidebar.completeEntryConfirmationBody', { berthNo: entry.berthNumber }),
      acceptIcon:"none",
      rejectIcon:"none",
      rejectButtonStyleClass:"p-button-text",
      accept: () => {
          this.completeEntry.emit(entry);
      },
      reject: () => {},
    });
  }

  isNoaCreator(): boolean {
    return this.authService.isNoaCreator();
  }

  shouldDisplayTime = validDate;

  getArrivalDate(entry: EntryDTO): Date | null {
    return entry.aisArrival && this.shouldDisplayTime(entry.aisArrival) ? entry.aisArrival : entry.eta;
  }

  getDepartureDate(entry: EntryDTO): Date | null {
    return entry.aisDeparture && this.shouldDisplayTime(entry.aisDeparture) ? entry.aisDeparture : entry.etd;
  }

  isAisDate(entry: EntryDTO, type: 'arrival' | 'departure'): boolean {
    if (type === 'arrival') {
      return entry.aisArrival !== null && this.shouldDisplayTime(entry.aisArrival);
    } else {
      return entry.aisDeparture !== null && this.shouldDisplayTime(entry.aisDeparture);
    }
  }

  getQuayName(quayBid: string | null): string {
    if (!quayBid) return '-';
    const quay = this.quays().find(q => q.bid === quayBid);
    return quay ? quay.name : '-';
  }

  getPurposeDisplay(purpose: string): string {
    if (!purpose) return '-';
    const purposeEnum = purposeOfCallToEnum(purpose);
    if (purposeEnum) {
      const translation = purposeOfCallToTranslation(purposeEnum);
      return translation || purpose;
    }
    return purpose;
  }

  getCargoTypes(entry: EntryDTO): string[] {
    if (!entry.provisions || entry.provisions.length === 0) return [];
    
    const commodities = entry.provisions
      .map(p => {
        const costType = this.allCostTypes().find(ct => ct.bid === p.costTypeBid);
        if (costType && costType.type === CostCategory.COMMODITY_DUE) {
          // Include quantity with the cargo type
          const quantities = p.quantities.map(q => `${q.quantity} ${q.unit || ''}`).join(', ');
          const baseName = quantities ? `${costType.name} (${quantities})` : costType.name;
          // Add recipient if present
          const recipient = p.recipient ? ` - ${p.recipient}` : '';
          return `${baseName}${recipient}`;
        }
        return null;
      })
      .filter(name => name !== null) as string[];
    
    return commodities;
  }

  getCargoTypesDisplay(entry: EntryDTO): string {
    const cargos = this.getCargoTypes(entry);
    if (cargos.length === 0) return '-';
    if (cargos.length === 1) return cargos[0];
    return `${cargos.length} cargo types`;
  }

  getCargoTypesTooltip(entry: EntryDTO): string {
    const cargos = this.getCargoTypes(entry);
    if (cargos.length === 0) return 'No cargo';
    return cargos.join('\n');
  }

  getCargoAmount(entry: EntryDTO): string {
    if (!entry.provisions || entry.provisions.length === 0) return '-';
    
    const commodityAmounts = entry.provisions
      .map(p => {
        const costType = this.allCostTypes().find(ct => ct.bid === p.costTypeBid);
        if (costType && costType.type === CostCategory.COMMODITY_DUE && p.quantities.length > 0) {
          const quantity = p.quantities[0];
          return `${quantity.quantity} ${quantity.unit || ''}`.trim();
        }
        return null;
      })
      .filter(amount => amount !== null);
    
    return commodityAmounts.length > 0 ? commodityAmounts.join(', ') : '-';
  }

  getInvoiceRecipient(entry: EntryDTO): string {
    if (!entry.provisions || entry.provisions.length === 0) return '-';
    
    const recipients = entry.provisions
      .map(p => p.recipient)
      .filter(recipient => recipient !== null && recipient !== undefined && recipient !== '');
    
    const uniqueRecipients = [...new Set(recipients)];
    return uniqueRecipients.length > 0 ? uniqueRecipients.join(', ') : '-';
  }

  getCargoOperations(cargoOperations: string): string {
    if (!cargoOperations) return '-';
    // Try to get translation for cargo operations
    const translationKey = `cargoOperations.${cargoOperations}`;
    const translated = this.translocoService.translate(translationKey);
    return translated !== translationKey ? translated : cargoOperations;
  }

  getServices(entry: EntryDTO): string[] {
    if (!entry.provisions || entry.provisions.length === 0) return [];
    
    const services = entry.provisions
      .map(p => {
        const costType = this.allCostTypes().find(ct => ct.bid === p.costTypeBid);
        if (costType && costType.type === CostCategory.SERVICE) {
          // Include quantity if available
          const quantities = p.quantities.map(q => `${q.quantity} ${q.unit || ''}`).join(', ');
          return quantities ? `${costType.name} (${quantities})` : costType.name;
        }
        return null;
      })
      .filter(name => name !== null) as string[];
    
    return services;
  }

  getServicesDisplay(entry: EntryDTO): string {
    const services = this.getServices(entry);
    if (services.length === 0) return '-';
    if (services.length === 1) return services[0];
    return `${services.length} services`;
  }

  getServicesTooltip(entry: EntryDTO): string {
    const services = this.getServices(entry);
    if (services.length === 0) return 'No services';
    return services.join('\n');
  }
}
