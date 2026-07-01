import { DatePipe, NgForOf, NgStyle } from '@angular/common';
import { Component, EventEmitter, inject, Input, OnChanges, OnInit, Output, SimpleChanges } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ButtonModule } from 'primeng/button';
import { TooltipModule } from 'primeng/tooltip';
import { getNoaStateColor } from '../../../../models/noa.model';
import { Quay } from '../../../../models/quay.model';
import { LocalizedDatePipe } from '../../../../pipes/LocalizedDatePipe';
import { QuayService } from '../../../../services/quay.service';
import { getArrival, getDeparture } from '../../../../utils/entry-utils';
import { EntryDTO, NoaDTO } from '../../../noa/models/form-models';
import { DISPLAY_NONE_ENTRY_STYLE } from "../reservations.component";

@Component({
  selector: 'app-quay-reservations',
  standalone: true,
  imports: [
    NgForOf,
    NgStyle,
    ButtonModule,
    TooltipModule,
    TranslocoDirective,
    LocalizedDatePipe,
  ],
  providers: [DatePipe],
  templateUrl: './quay-reservations.component.html',
  styleUrls: ['./quay-reservations.component.scss']
})
export class QuayReservationsComponent implements OnInit, OnChanges {
  @Input() allQuays: Quay[] = [];
  @Input() currentDate: Date | undefined;
  @Input() daysOfWeek: Date[] = [];
  @Input() public: boolean = false;
  @Output() noaSelected = new EventEmitter<{ noa: NoaDTO | null | undefined, entry: EntryDTO | null | undefined }>();
  @Output() dateChanged = new EventEmitter<Date>();

  private quayService = inject(QuayService);
  private datePipe = inject(DatePipe);

  quayOccupancy: any[] = [];

  ngOnInit() {
    this.fetchAllQuaysOccupancy();
  }

  ngOnChanges(changes: SimpleChanges) {
     if ((changes['currentDate'] || changes['daysOfWeek']) && !changes['allQuays']) {
        this.fetchAllQuaysOccupancy();
      }
  }

  fetchAllQuaysOccupancy() {
    if (!this.allQuays || this.allQuays.length === 0) return;
    
    const startDate = new Date(this.currentDate!);
    const endDate = new Date(this.currentDate!);
    endDate.setDate(endDate.getDate() + 6);

    this.quayService.getAllQuayOccupancy(startDate, endDate).subscribe(noas => {
      this.quayOccupancy = this.allQuays.map(quay => ({
        quay: quay,
        noas: noas.filter(noa =>
          noa.entries.some(entry => entry.quayBid === quay.bid)
        )
      }));
    });
  }

  changeDate(numberOfDays: number) {
    this.currentDate!.setDate(this.currentDate!.getDate() + numberOfDays);
    this.dateChanged.emit(this.currentDate!);
  }

  getAllQuayNoas(quay: Quay): NoaDTO[] {
    const quayData = this.quayOccupancy.find(qo => qo.quay.bid === quay.bid);
    if (!quayData) return [];
    
    const weekStart = new Date(this.daysOfWeek[0]);
    weekStart.setHours(0, 0, 0, 0);
    const weekEnd = new Date(this.daysOfWeek[this.daysOfWeek.length - 1]);
    weekEnd.setHours(23, 59, 59, 999);
    
    const seenBids = new Set<number>();
    const uniqueNoas: NoaDTO[] = [];
    
    for (const noa of quayData.noas) {
      if (seenBids.has(noa.bid)) continue;
      
      const hasMatchingEntry = noa.entries.some((entry: EntryDTO) => {
        if (!entry.quayBid || entry.quayBid !== quay.bid) return false;
        const arrival = getArrival(entry);
        const departure = getDeparture(entry);
        if (!arrival || !departure) return false;
        
        // Check if the entry overlaps with the current week
        // Entry must start before week ends AND end after week starts
        return arrival.getTime() <= weekEnd.getTime() && departure.getTime() >= weekStart.getTime();
      });
      
      if (hasMatchingEntry) {
        seenBids.add(noa.bid);
        uniqueNoas.push(noa);
      }
    }
    
    return uniqueNoas;
  }

  getQuayOccupancyStyleSpanning(noa: NoaDTO, quay: Quay, index: number): { [key: string]: string } {
    if (!noa.entries || noa.entries.length === 0) {
      return DISPLAY_NONE_ENTRY_STYLE
    }

    const entry = noa.entries.find(e => e.quayBid === quay.bid);

    if (!entry) {
      return DISPLAY_NONE_ENTRY_STYLE;
    }

    const eta = getArrival(entry);
    const etd = getDeparture(entry);

    const weekStart = new Date(this.daysOfWeek[0]);
    weekStart.setHours(0, 0, 0, 0);
    const weekEnd = new Date(this.daysOfWeek[this.daysOfWeek.length - 1]);
    weekEnd.setHours(23, 59, 59, 999);

    if (!eta || !etd || etd < weekStart || eta > weekEnd) {
      return DISPLAY_NONE_ENTRY_STYLE;
    }

    // Calculate position across the entire week
    const weekDuration = weekEnd.getTime() - weekStart.getTime();
    const visibleStart = eta > weekStart ? eta : weekStart;
    const visibleEnd = etd < weekEnd ? etd : weekEnd;
    
    const leftPercentage = ((visibleStart.getTime() - weekStart.getTime()) / weekDuration) * 100;
    const widthPercentage = ((visibleEnd.getTime() - visibleStart.getTime()) / weekDuration) * 100;

    let backgroundColor = 'green';
    if (entry && entry.state) {
      backgroundColor = getNoaStateColor(entry.state);
    }

    // Calculate vertical position and height based on bollards
    const totalBollards = quay.bollardsTo - quay.bollardsFrom + 1;
    const bollardFrom = entry.bollardFrom ?? quay.bollardsFrom;
    const bollardTo = entry.bollardTo ?? quay.bollardsTo;
    const bollardsOccupied = bollardTo - bollardFrom + 1;
    
    // Calculate position from the top of the quay row
    const topPercentage = ((bollardFrom - quay.bollardsFrom) / totalBollards) * 100;
    const heightPercentage = (bollardsOccupied / totalBollards) * 100;

    return {
      left: `${leftPercentage}%`,
      width: `${widthPercentage}%`,
      top: `${topPercentage}%`,
      height: `${heightPercentage}%`,
      backgroundColor: backgroundColor
    };
  }

  getQuayTooltipText(noa: NoaDTO, t: any): string {
    if (!noa || !noa.entries || noa.entries.length === 0) return '';
    const entry = noa.entries[0];
    const eta = this.getArrival(entry);
    const etd = this.getDeparture(entry);
    const name = noa.ship?.name ? `${t('vesselName')}: ${noa.ship.name}` : '';
    const imo = noa.ship?.imo ? `${t('imo')}: ${noa.ship.imo}` : '';
    return `${t('eta')}: ${eta ? this.datePipe.transform(eta, 'dd/MM/yyyy HH:mm') : ''}\n` +
        `${t('etd')}: ${etd ? this.datePipe.transform(etd, 'dd/MM/yyyy HH:mm') : ''}\n` +
        `${name}\n${imo}`;
  }

  onQuayNoaClick(noa: NoaDTO) {
    if (noa && noa.entries && noa.entries.length > 0) {
      this.noaSelected.emit({ noa: noa, entry: noa.entries[0] });
    }
  }

  getArrival(entry: EntryDTO | null | undefined): Date | undefined {
    if (entry === null || entry === undefined)
      return undefined;
    return new Date(entry.aisArrival ?? entry.eta ?? undefined);
  }

  getDeparture(entry: EntryDTO | null | undefined): Date | undefined {
    if (entry === null || entry === undefined)
      return undefined;
    return new Date(entry.aisDeparture ?? entry.etd ?? undefined);
  }
}
