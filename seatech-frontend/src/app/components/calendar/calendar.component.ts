import { Component, inject, input, Input, OnInit, ViewChild } from '@angular/core';
import { ReservationsComponent } from './reservations/reservations.component';
import { MapComponent } from './map/map.component';
import { Quay } from '../../models/quay.model';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { QuayService } from '../../services/quay.service';
import { DialogModule } from 'primeng/dialog';
import { EntryDTO, NoaDTO } from '../noa/models/form-models';
import {finalize, forkJoin, map, Observable, take, tap} from 'rxjs';
import { LayoutWithHeaderComponent } from '../layout-with-header/layout-with-header.component';
import {DatePipe, NgIf, NgTemplateOutlet} from '@angular/common';
import { FormGroup } from '@angular/forms';
import {TranslocoDirective, TranslocoPipe} from '@jsverse/transloco';
import { Store } from '@ngrx/store';
import { selectQuay } from '../../store/quays/quays.reducer';
import {MessageModule} from 'primeng/message';
import { TooltipModule } from "primeng/tooltip";
import { environment } from '../../../environments/environment';
import { MapVesselfinderComponent } from "./map-vesselfinder/map-vesselfinder.component";

@Component({
  selector: 'app-calendar',
  standalone: true,
  imports: [
    ReservationsComponent,
    MapComponent,
    ButtonDirective,
    DialogModule,
    LayoutWithHeaderComponent,
    NgTemplateOutlet,
    TranslocoPipe,
    NgIf,
    MessageModule,
    TranslocoDirective,
    TooltipModule,
    MapVesselfinderComponent,
  ],
  providers: [DatePipe],
  templateUrl: './calendar.component.html',
  styleUrls: ['./calendar.component.scss'],
})
export class CalendarComponent implements OnInit {
  @ViewChild('map') map!: MapComponent;
  @ViewChild('mapVesselfinder') mapVesselfinder!: MapVesselfinderComponent;

  @Input() noa: NoaDTO | undefined = undefined;
  @Input() showDetails = true;
  @Input() readonly = false;
  @Input() calendarData: FormGroup | undefined = undefined
  @Input() public = false;
  @Input() formattedDifferences: { [bid: string]: { [key: string]: { original: any; edited: any; headerOnly?: boolean } } } = {};
  selectedEntry = input<EntryDTO>();

  quays: Quay[] = [];
  selectedQuay: Quay | undefined = undefined;
  blockedBollards: number[] = [];
  fittingQuays: Quay[] = []
  showAllQuays: boolean = false;
  enablePublicCalendar: boolean = environment.enablePublicCalendar;

  router = inject(Router);
  route = inject(ActivatedRoute);
  quayService = inject(QuayService);
  store = inject(Store);

  initialized: boolean = false;

  ngOnInit() {
    this.route.data.subscribe(data => {
      if (data['readonly'] !== undefined) this.readonly = data['readonly'];
      if (data['public'] !== undefined) this.public = data['public'];
      if (data['showAllQuays'] !== undefined) this.showAllQuays = data['showAllQuays'];
    });

    this.initializeQuays();
  }

  private initializeQuays() {
    if (!this.noa) {
      this.fetchAllQuays();
    } else {
      this.fetchFittingQuays();
    }
  }

  private fetchAllQuays() {
    const $request = this.public
        ? this.quayService.getQuays()
        : this.store.select(selectQuay).pipe(map((quays) => [...(quays || [])]));

    return this.fetchQuays<Quay[]>($request, (quays) => this.handleQuayResponse(quays, []));
  }

  private fetchFittingQuays() {
    const fittingQuays$ = this.quayService.getFittingQuays(this.selectedEntry()!);
    const allQuays$ = this.store.select(selectQuay).pipe(
      map((quays) => [...quays]),
      take(1)
    );

    forkJoin([fittingQuays$, allQuays$]).subscribe(([fitting, allQuays]) => {
      this.fittingQuays = fitting.quays;
      this.blockedBollards = fitting.bollards;
      this.handleQuayResponse(allQuays, fitting.bollards);
      this.initialized = true;
    });
  }

  private fetchQuays<T>(request: Observable<T>, callback: (response: T) => void) {
    request.pipe(
      tap(callback),
      finalize(() => (this.initialized = true))
    ).subscribe();
  }

  private handleQuayResponse(quays: Quay[], bollards: number[]) {
    if (!quays) return;
    this.quays = this.sortedQuays(quays);
    this.selectedQuay = this.setupQuay();
    this.blockedBollards = bollards;
  }

  private sortedQuays(quays: Quay[]) {
    return quays.sort((a: Quay, b: Quay) => a.name.localeCompare(b.name));
  }

  private setupQuay(): Quay | undefined {
    const quayBid = this.selectedEntry()?.quayBid;
    if (quayBid != null) {
      const byBid = this.quays.find((quay: Quay) => quay.bid === quayBid);
      if (byBid) return byBid;
    }
    if (this.fittingQuays.length > 0) {
      const firstFitting = this.quays.find(
        quay => this.fittingQuays.some(fit => fit.bid === quay.bid)
      );
      if (firstFitting) return firstFitting;
    }
    return this.quays[0];
  }

  switchQuay(index: number) {
    if (!this.selectedQuay) return;
    const currentIndex = this.quays.indexOf(this.selectedQuay);
    const newIndex =
      (currentIndex + index + this.quays.length) % this.quays.length;
    this.selectedQuay = this.quays[newIndex];
    if (this.noa) {
      this.map?.selectQuay(this.selectedQuay);
    }
  }

  onMapInitialized() {
    if (!this.selectedQuay) return;
    this.map?.selectQuay(this.selectedQuay);
  }

  get isSelectedQuayNotFitting(): boolean {
    return this.selectedQuay !== undefined && !this.fittingQuays.some(q => q.bid === this.selectedQuay?.bid);
  }

  openPublicCalendar() {
    window.open('/public-calendar', '_blank');
  }

  async captureMapImage(): Promise<Blob | null> {
    if (environment.formStep4MapType === "vesselfinderEmbed" && this.mapVesselfinder) {
      return await this.mapVesselfinder.captureImage();
    }
    return null;
  }

  protected readonly environment = environment;
}
