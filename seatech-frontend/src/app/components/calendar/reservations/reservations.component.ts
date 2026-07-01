import {
  Component,
  inject, input,
  Input,
  OnChanges, OnInit,
  SimpleChanges,
  ViewChild
} from '@angular/core';
import {TableModule} from 'primeng/table';
import {Calendar, CalendarModule} from 'primeng/calendar';
import {CdkDrag, CdkDragEnd, CdkDragMove} from '@angular/cdk/drag-drop';

import {Quay} from '../../../models/quay.model';
import {DatePipe, NgForOf, NgIf, NgStyle} from '@angular/common';
import {QuayService} from '../../../services/quay.service';
import { EntryDTO, NoaDTO } from '../../noa/models/form-models';
import {FormGroup, FormsModule} from '@angular/forms';
import {getNoaStateColor} from '../../../models/noa.model';
import {NoaDetailsComponent} from '../../noa-details/noa-details.component';
import {ToastModule} from 'primeng/toast';
import {TooltipModule} from 'primeng/tooltip';
import {translate, TranslocoDirective, TranslocoService} from '@jsverse/transloco';
import {ContextMenu, ContextMenuModule} from 'primeng/contextmenu';
import {MenuItem} from 'primeng/api';
import {Router} from '@angular/router';
import {AuthService} from '../../../services/auth.service';
import {LocalizedDatePipe} from '../../../pipes/LocalizedDatePipe';
import { QuayReservationsComponent } from "./quay-reservations/quay-reservations.component";
import { getArrival, getDeparture } from "../../../utils/entry-utils";

export const DISPLAY_NONE_ENTRY_STYLE =  {
  left: '0%',
  width: '0%',
  display: 'none'
};


@Component({
  selector: 'app-reservations',
  standalone: true,
  imports: [
    TableModule,
    NgForOf,
    NgStyle,
    NgIf,
    FormsModule,
    CalendarModule,
    CdkDrag,
    NoaDetailsComponent,
    ToastModule,
    TooltipModule,
    TranslocoDirective,
    ContextMenuModule,
    LocalizedDatePipe,
    QuayReservationsComponent,
  ],
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.scss']
})
export class ReservationsComponent implements OnChanges, OnInit {
  @Input() selectedQuay: Quay | undefined = undefined;
  @Input() allQuays: Quay[] = [];
  @Input() noa: NoaDTO | undefined = undefined;
  @Input() blockedBollards: number[] | undefined = [];
  @Input() showDetails: boolean = true;
  @Input() readonly: boolean = false;
  @Input() calendarData!: FormGroup | undefined;
  @Input() public: boolean = false;
  selectedEntry = input<EntryDTO>();


  private router = inject(Router);
  private translocoService = inject(TranslocoService);
  private datePipe = inject(DatePipe);

  @ViewChild('calendar') calendar: Calendar | undefined;
  @ViewChild('cm') cm: ContextMenu | undefined;

  items: MenuItem[]=[];

  private quayService = inject(QuayService);
  private authService = inject(AuthService);

  selectedNoa: { noa: NoaDTO | null | undefined, entry: EntryDTO | null | undefined } | null | undefined  = {noa: this.noa, entry: this.selectedEntry()};

  noaPut: boolean = false;
  daysOfWeek: Date[] = [];
  bollardOccupancy: any[] = [];
  currentDate: Date | undefined;
  hoveredBollard: number | null = null;
  hoveredDay: Date | null = null;

  ngOnInit() {
    this.items = [{
      label: translate('edit'),
      icon: "pi pi-pen-to-square",
      command: () => this.navigateToNoa()
    }]
  }

  ngOnChanges(changes: SimpleChanges) {
    if (changes['selectedQuay'] && this.selectedQuay) {
      this.generateDaysOfWeek();
      this.fetchBollardOccupancy();
      // If the selectedQuay changes and the user is not in the noa edit mode the selected noa should reset.
      if (this.noa == undefined) {
        this.selectedNoa = null;
      }
    } else if (changes['selectedEntry'] && this.selectedEntry()) {
      this.currentDate = getArrival(this.selectedEntry())!.getTime() !== 0 ? getArrival(this.selectedEntry()!): this.currentDate;
      this.generateDaysOfWeek();
      this.fetchBollardOccupancy();
    } else if (changes['allQuays'] && this.allQuays.length > 0) {
      this.generateDaysOfWeek();
    }
  }

  generateDaysOfWeek() {
    if (this.currentDate == null && this.noa != undefined) {
      this.currentDate =  getArrival(this.selectedEntry())!;
      this.selectedNoa = {noa: this.noa, entry: this.selectedEntry()!};
    } else if (this.currentDate == null) {
      this.currentDate = new Date();
    }
    const today = new Date(this.currentDate);
    this.daysOfWeek = Array.from({length: 7}, (_, i) => {
      const date = new Date(today);
      date.setDate(today.getDate() + i);
      date.setHours(23, 59, 59, 999);
      return date;
    });
  }

  fetchBollardOccupancy() {
    if (this.selectedQuay) {
      const startDate = new Date(this.currentDate!);
      const endDate = new Date(this.currentDate!);
      endDate.setDate(endDate.getDate() + 6);

      this.quayService.getQuayOccupancy(this.selectedQuay.bid, startDate, endDate).subscribe(data => {
        if (this.noa) {
          data = data.filter(noa => noa.bid !== this.noa!.bid);
          data.push(this.noa!);
        }
        this.bollardOccupancy = this.processOccupancyData(data);
      });
    }
  }

  /**
   * Processes the occupancy data for the given NOA (Notice of Arrival) forms.
   *
   * This method creates a map of bollard occupancy for each day of the week.
   * It iterates through the provided NOA data and updates the occupancy map
   * based on the arrival and departure dates of each NOA.
   *
   * @param data - An array of NOA form data.
   * @returns An array of objects representing the occupancy of each bollard.
   */
  processOccupancyData(data: NoaDTO[]): any[] {
    if (!this.selectedQuay) return [];
    const {dayBoundaries, occupancyMap} = this.prepareOccupancyMap();

    for (const noa of data) {
      for (const entry of noa.entries) {
        if (entry.bollardFrom == null || entry.bollardTo == null || entry.quayBid == null || entry.quayBid !== this.selectedQuay.bid) continue;

        const eta = getArrival(entry);
        const etd = getDeparture(entry);
        if (!eta || !etd) continue;

        for (let bollard = entry.bollardFrom; bollard <= entry.bollardTo; bollard++) {
          if (bollard < this.selectedQuay.bollardsFrom || bollard > this.selectedQuay.bollardsTo) continue;

          for (const { iso, startOfDay, endOfDay } of dayBoundaries) {
            if (eta <= endOfDay && etd >= startOfDay) {
              occupancyMap[bollard][iso].push({ noa, entry });
            }
          }
        }
      }
    }

    return Object.entries(occupancyMap).map(([bollard, occupancy]) => ({
      bollard: Number(bollard),
      occupancy
    }));
  }

  /**
   * Check if the bollard is occupied on a given date
   */
  private prepareOccupancyMap() {
    const dayBoundaries = this.daysOfWeek.map(day => {
      const startOfDay = new Date(day);
      startOfDay.setHours(0, 0, 0, 0);
      const endOfDay = new Date(day);
      endOfDay.setHours(23, 59, 59, 999);
      return {iso: day.toISOString(), startOfDay, endOfDay};
    });

    const occupancyMap: Record<number, Record<string, Array<{ noa: NoaDTO | null, entry: EntryDTO | null }>>> = {};
    for (let bollard = this.selectedQuay!.bollardsFrom; bollard <= this.selectedQuay!.bollardsTo; bollard++) {
      occupancyMap[bollard] = {};
      dayBoundaries.forEach(({iso}) => {
        occupancyMap[bollard][iso] = [];
      });
    }
    return {dayBoundaries, occupancyMap};
  }

  /**
   * Check if the bollard is occupied on a given date
   */
  getOccupancy(bollard: number, day: Date): Array<{ entry: EntryDTO | null, noa: NoaDTO | null }> {
    try {
      const dayString = day.toISOString();
      const bollardData = this.bollardOccupancy.find(b => b.bollard === bollard);
      return bollardData ? bollardData.occupancy[dayString] : [];
    } catch (e) {
      return [];
    }
  }

  /**
   * Get the width, height and left offset of a given noa block on the calendar
   */
  getOccupancyStyle(entry: EntryDTO | null, day: any): { [key: string]: string } {
    if (entry==null) {
      return DISPLAY_NONE_ENTRY_STYLE;
    }

    const etaTime = getArrival(entry)!.getTime();
    const etdTime = getDeparture(entry)!.getTime();
    const startOfDay = new Date(day);
    startOfDay.setHours(0, 0, 0, 0);
    const endOfDay = new Date(day);
    endOfDay.setHours(23, 59, 59, 999);
    let leftPercentage = 0;
    let widthPercentage = 0;
    const heightPercentage = (entry.bollardTo! - entry.bollardFrom! + 1) * 100

    const __ret = this.getNoaBarSize(etaTime, startOfDay, leftPercentage, widthPercentage, etdTime, endOfDay);
    leftPercentage = __ret.leftPercentage;
    widthPercentage = __ret.widthPercentage;
    let backgroundColor = 'green';
    if (entry && entry.state) {
      backgroundColor = getNoaStateColor(entry.state);
    }
    return {
      left: `${leftPercentage}%`,
      width: `calc(${widthPercentage}% + ${this.getDayDifference(etaTime, etdTime)}px)  `,
      height: `${heightPercentage}%`,
      backgroundColor: backgroundColor
    };
  }

  getDayDifference(date1: number, date2: number) {
    const oneDay = 24 * 60 * 60 * 1000; // Hours * minutes * seconds * milliseconds
    const diffInTime = date2 - date1;
    return Math.round(diffInTime / oneDay);
  }

  private getNoaBarSize(etaTime: number, startOfDay: Date, leftPercentage: number, widthPercentage: number, etdTime: number, endOfDay: Date) {
    // Noa start time is before the current page of the calendar
    if (etaTime - startOfDay.getTime() < 0) {
      leftPercentage = -5;
      let lastTime = new Date(new Date(this.daysOfWeek[0]).setHours(0, 0, 0, 0)).getTime();
      widthPercentage = ((etdTime - lastTime) / (endOfDay.getTime() - startOfDay.getTime())) * 100 + 5;
    } else {
      let lastDay = new Date(this.daysOfWeek[this.daysOfWeek.length - 1].setHours(23, 59, 59, 999)).getTime();
      leftPercentage = ((etaTime - startOfDay.getTime()) / (endOfDay.getTime() - startOfDay.getTime())) * 100;
      // Noa end time is after the current page of the calendar
      if (etdTime - lastDay > 0) {
        widthPercentage = ((lastDay - etaTime) / (endOfDay.getTime() - startOfDay.getTime())) * 100 + 10;
      } else {
        // Noa end and start times are within the boundaries of the calendars
        widthPercentage = ((etdTime - etaTime) / (endOfDay.getTime() - startOfDay.getTime())) * 100;
      }
    }
    return {leftPercentage, widthPercentage};
  }

  getOccupancyStyleForHover(eta: Date, etd: Date, day: Date, bollard: number): { [key: string]: string } {
    const etaTime = new Date(eta).getTime();
    const etdTime = new Date(etd).getTime();
    const startOfDay = new Date(eta);
    startOfDay.setHours(0, 0, 0, 0);
    const endOfDay = new Date(eta);
    endOfDay.setHours(23, 59, 59, 999);

    const daysDifference = Math.floor((day.getTime() - etaTime) / (1000 * 60 * 60 * 24));
    const leftPercentage = Math.round(((etaTime - startOfDay.getTime()) / (endOfDay.getTime() - startOfDay.getTime())) * 100) - (daysDifference * 100);
    const widthPercentage = ((etdTime - etaTime) / (endOfDay.getTime() - startOfDay.getTime())) * 100;
    const heightPercentage = Math.min(3, this.selectedQuay!.bollardsTo - bollard + 1) * 100;

    return {
      left: `calc(${leftPercentage}% - ${daysDifference}px)`,
      width: `${widthPercentage}%`,
      height: `${heightPercentage}%`,
    };
  }

  changeDate(numberOfDays: number) {
    this.currentDate!.setDate(this.currentDate!.getDate() + numberOfDays);
    this.generateDaysOfWeek();
    if (this.selectedQuay) {
      this.fetchBollardOccupancy();
    }
    this.calendar?.updateInputfield();
  }

  isFirstCell(bollard: number, day: Date, entry: EntryDTO | null): boolean {
    if (!entry) return false;
    const days = this.daysOfWeek;
    const startIndex = days.findIndex(d => d.getTime() === day.getTime());
    for (let i = startIndex - 1; i >= 0; i--) {
      let entriesOnDay = this.getOccupancy(bollard, days[i]);
      if (entriesOnDay.some(e => e.entry && e.entry === entry)) {
        return false;
      }
    }
    return bollard == entry.bollardFrom;
  }

  isDateMatch(day: Date): boolean {
    if (!this.selectedEntry()) return false;

    const etaDate = getArrival(this.selectedEntry())!;
    const etdDate = getDeparture(this.selectedEntry())!;
    const dayDate = new Date(day);
    etaDate.setHours(0, 0, 0, 0);
    etdDate.setHours(23, 59, 59, 999);
    dayDate.setHours(0, 0, 0, 0);
    return dayDate <= etdDate && dayDate >= etaDate;
  }

  isCellBlocked(bollard: number, day: Date): boolean {
    if (!this.blockedBollards || !this.selectedEntry()) return false;

    if (!this.blockedBollards.includes(bollard)) return false;

    return this.isDateMatch(day);
  }

  onMouseOver(bollard: number, day: Date) {
    if (this.isDateMatch(day)) {
      this.hoveredBollard = bollard;
      this.hoveredDay = day;
    }
  }

  onMouseLeave() {
    this.hoveredBollard = null;
    this.hoveredDay = null;
  }

  onCellClick(bollard: number, day: Date) {
    // Selecting the bollard for the NOA
    if (this.readonly) return;

    const occupancyArr = this.getOccupancy(bollard, day);
    if (!this.noa) {
      const occ = occupancyArr.find(o => o.noa !== null && o.entry !== null);
      if (occ) {
        this.selectedNoa = { noa: occ.noa, entry: occ.entry };
      }
    }

    const bollardOccupied = this.blockedBollards ? this.blockedBollards.includes(bollard) : false;
    if (this.noaPut || bollardOccupied || !this.noa) return;

    this.bollardOccupancy.push(this.noa);
    this.selectedEntry()!.bollardFrom = bollard;
    this.selectedEntry()!.bollardTo = this.getMaxSizeBasedOnOccupancy(bollard);
    this.selectedEntry()!.quayBid = this.selectedQuay!.bid;
    this.setCalendarFormValues();
    this.fetchBollardOccupancy();
    this.noaPut = true;
  }

  private getMaxSizeBasedOnOccupancy(bollard: number) {
    let maxSize = 0;
    for (let i = bollard + 1; i < bollard + 3; i++) {
      if (this.blockedBollards!.includes(i)) {
        break;
      }
      maxSize++;
    }
    return Math.min(bollard + maxSize, this.selectedQuay!.bollardsTo);
  }

  getHoverStyle(bollard: number, day: Date): { [key: string]: string } {
    let bollardOccupied = this.blockedBollards ? this.blockedBollards.includes(bollard) : false;
    if (!bollardOccupied && !this.noaPut) {
      return this.getOccupancyStyleForHover(getArrival(this.selectedEntry())!, getDeparture(this.selectedEntry())!, day, bollard);
    }
    return DISPLAY_NONE_ENTRY_STYLE;
  }

  lastPointerPosition: { x: number, y: number } | null = null;
  initialPointerY: number | null = null;

  onResizeMoved(event: CdkDragMove) {
    if (this.initialPointerY===null) {
      this.initialPointerY = event.pointerPosition.y;
    }
    this.lastPointerPosition = event.pointerPosition;
  }

  onResizeEnded(bollard: number, day: Date, edge: 'top' | 'bottom') {
    if (this.lastPointerPosition && this.initialPointerY!==null) {
      const distanceY = this.lastPointerPosition.y - this.initialPointerY;
      const newBollard = this.calculateNewBollard(distanceY, bollard, false);
      this.updateOccupancyBlockBollard(bollard, newBollard, day, edge);
      this.initialPointerY = null; // Reset the initial pointer position
    }
  }

  calculateNewBollard(distanceY: number, currentBollard: number, drag: boolean): number {
    let rowHeight = 31;
    if (drag) {
      rowHeight = 31;
    }
    if (distanceY > 0) {
      distanceY += 18;
    } else {
      distanceY -= 18;
    }
    const bollardsToAdd = Math.trunc(distanceY / rowHeight);
    return currentBollard + bollardsToAdd;
  }

  updateOccupancyBlockBollard(oldBollard: number, newBollard: number, day: Date, edge: 'top' | 'bottom' | 'drag') {
    const occupancyArr = this.getOccupancy(oldBollard, day);
    // Find the entry matching the selectedEntry
    const occ = occupancyArr.find(o => o.entry && o.entry.bid === this.selectedEntry()!.bid);
    if (occ && occ.entry) {
      let isOccupied = false;
      if (edge === 'top') {
        this.handleTopDrag(newBollard, isOccupied);
      } else if (edge === 'bottom') {
        const __ret = this.handleBottomDrag(newBollard, isOccupied);
        newBollard = __ret.newBollard;
        isOccupied = __ret.isOccupied;
        if (!isOccupied) {
          this.selectedEntry()!.bollardTo = newBollard;
        }
      } else {
        this.handleDragging(newBollard, isOccupied);
      }
      this.setCalendarFormValues();
      this.checkAndHandleMovingOverBounds();
      this.fetchBollardOccupancy();
    }
  }

  private setCalendarFormValues() {
    let entry = this.selectedEntry()!;
    this.calendarData!.patchValue({
      bollardFrom: entry.bollardFrom,
      bollardTo: entry.bollardTo,
      quayBid: entry.quayBid
    });
  }

  private checkAndHandleMovingOverBounds() {
    let entry = this.selectedEntry()!;
    if (entry.bollardTo! > this.selectedQuay!.bollardsTo!) {
      entry.bollardTo = this.selectedQuay!.bollardsTo!;
    }
    if (entry.bollardFrom! < this.selectedQuay!.bollardsFrom!) {
      entry.bollardFrom = this.selectedQuay!.bollardsFrom!;
    }
    if (entry.bollardTo! < entry.bollardFrom!) {
      entry.bollardTo = entry.bollardFrom!;
    }
  }

  private handleDragging(newBollard: number, isOccupied: boolean) {
    // Dragging motion
    let entry = this.selectedEntry()!;
    const size = entry.bollardTo! - entry.bollardFrom!; // get height of the noa
    // Check if the new bollard is within the quay boundaries
    if (newBollard > this.selectedQuay!.bollardsTo) {
      newBollard = this.selectedQuay!.bollardsTo;
      for (let i = newBollard - size; i <= newBollard; i++) {
        if (this.blockedBollards && this.blockedBollards.includes(i)) {
          isOccupied = true;
          break;
        }
      }
      if (!isOccupied) {
        entry.bollardFrom = newBollard - size;
        entry.bollardTo = newBollard;
      }
    } else {
      // If it's dragged beyond the top
      if (newBollard < this.selectedQuay!.bollardsFrom) {
        newBollard = this.selectedQuay!.bollardsFrom;
      }
      // regular case
      for (let i = newBollard; i <= newBollard + size; i++) {
        if (this.blockedBollards && this.blockedBollards.includes(i)) {
          isOccupied = true;
          break;
        }
      }
      if (!isOccupied) {
        entry.bollardFrom = newBollard;
        entry.bollardTo = newBollard + size;
      }
    }
    return {newBollard, isOccupied};
  }

  private handleBottomDrag(newBollard: number, isOccupied: boolean) {
    let entry = this.selectedEntry()!
    if (newBollard > this.selectedQuay!.bollardsTo!) {
      newBollard = this.selectedQuay!.bollardsTo!;
    }
    if (newBollard < entry.bollardFrom!) {
      isOccupied = true;
    }
    for (let i = entry.bollardTo!; i <= newBollard!; i++) {
      if (this.blockedBollards && this.blockedBollards.includes(i)) {
        isOccupied = true;
        break;
      }
    }
    return {newBollard, isOccupied};
  }

  private handleTopDrag(newBollard: number, isOccupied: boolean) {
    let entry = this.selectedEntry()!;
    if (newBollard < this.selectedQuay!.bollardsFrom!) {
      newBollard = this.selectedQuay!.bollardsFrom!;
    }
    if (newBollard > entry.bollardTo!) {
      isOccupied = true
    }
    for (let i = newBollard; i <= entry.bollardTo!; i++) {
      if (this.blockedBollards && this.blockedBollards.includes(i)) {
        isOccupied = true;
        break;
      }
    }
    if (!isOccupied) {
      entry.bollardFrom = newBollard;
    }
    return {newBollard, isOccupied};
  }

  onDragMoved(event: CdkDragMove) {
    if (this.initialPointerY===null) {
      this.initialPointerY = event.pointerPosition.y;
    }
    this.lastPointerPosition = event.pointerPosition;
  }

  onDragEnded(event: CdkDragEnd) {
    if (this.lastPointerPosition && this.initialPointerY!==null) {
      const distanceY = this.lastPointerPosition.y - this.initialPointerY;
      const newBollard = this.calculateNewBollard(distanceY, event.source.data.bollard, true);
      this.updateOccupancyBlockBollard(event.source.data.bollard, newBollard, event.source.data.day, 'drag');
      this.initialPointerY = null;
    }
  }

  onRightClick(event: MouseEvent, entry: EntryDTO | null) {
    if (this.readonly)
      return;
    event.preventDefault();
    if (entry && entry.bid === this.selectedEntry()?.bid ) {
      this.noaPut = false;
      const bollardData = this.bollardOccupancy.find(b => b.bollard===entry.bollardFrom);
      bollardData.occupancy[new Date(getArrival(entry)!.setHours(23, 59, 59, 999)).toISOString()].entry = null;

      entry.bollardFrom = null;
      entry.bollardTo = null;
      entry.quayBid = null;
      this.setCalendarFormValues();
      this.fetchBollardOccupancy();
    }
  }

  onContextMenu(event: any, bollard: number, day: Date) {
    if (!this.noa) {
      this.onCellClick(bollard, day);
      this.items[0].label = this.authService.canEditEntry(this.selectedNoa!.entry!) ? translate('edit') : translate('preview');
      this.cm!.show(event);
    }
  }

  navigateToNoa() {
    let bid = this.selectedNoa?.noa?.bid;
    let entryNumber = this.selectedNoa?.noa?.entries.findIndex(e => e === this.selectedNoa?.entry);

    if (!bid) return;
    this.router.navigate(['/noa'], {
      queryParams: {
        bid: bid,
        entryNumber: entryNumber !== undefined ? entryNumber+1 : undefined
      },
    });
  }

  getTooltipText(occ: { noa: NoaDTO | null, entry: EntryDTO | null }, t: any): string {
    if (!occ.entry) return '';
    const eta = getArrival(occ.entry);
    const etd = getDeparture(occ.entry);
    const name = occ.noa?.ship?.name ? `${t('vesselName')}: ${occ.noa.ship.name}` : '';
    const imo = occ.noa?.ship?.imo ? `${t('imo')}: ${occ.noa.ship.imo}` : '';
    const length = occ.noa?.ship?.length ? `${t('length')}: ${occ.noa.ship.length} m` : '';
    return `${t('eta')}: ${eta ? this.datePipe.transform(eta, 'dd/MM/yyyy HH:mm') : ''}\n` +
        `${t('etd')}: ${etd ? this.datePipe.transform(etd, 'dd/MM/yyyy HH:mm') : ''}\n` +
        `${name}\n${imo}\n${length}`;
  }

  onPublicCalendarNoaSelected(event: { noa: NoaDTO | null | undefined, entry: EntryDTO | null | undefined }) {
    this.selectedNoa = event;
  }

  onPublicCalendarDateChanged(date: Date) {
    this.currentDate = date;
    this.generateDaysOfWeek();
    this.calendar?.updateInputfield();
  }
}
