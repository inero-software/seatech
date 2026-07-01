import { Component, computed, inject, OnDestroy, OnInit, signal, ViewChild, WritableSignal } from '@angular/core';
import { LayoutWithHeaderComponent } from '../layout-with-header/layout-with-header.component';
import { ToastModule } from 'primeng/toast';
import { Router } from '@angular/router';
import { MessageService, TreeTableNode } from 'primeng/api';
import { DatePipe, NgIf, NgStyle } from '@angular/common';
import { TreeTable, TreeTableModule } from 'primeng/treetable';
import { EntryDTO, NoaDTO } from '../noa/models/form-models';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { CalendarModule } from 'primeng/calendar';
import { DropdownModule } from 'primeng/dropdown';
import { SidebarModule } from 'primeng/sidebar';
import {
  DEFAULT_NOA_CRITERIA,
  getNoaStateColor,
  NoaCriteriaDto,
  NoaSortBy,
  NoaState,
  SortDirection,
} from '../../models/noa.model';
import { NoaApiService } from '../../services/noa-api.service';
import { NoaDetailsComponent } from '../noa-details/noa-details.component';
import { AuthService } from '../../services/auth.service';
import { InputNumberModule } from 'primeng/inputnumber';
import { InputTextModule } from 'primeng/inputtext';
import { CheckboxModule } from 'primeng/checkbox';
import { MultiSelectModule } from 'primeng/multiselect';
import { AccordionModule } from 'primeng/accordion';
import { SelectButtonModule } from 'primeng/selectbutton';
import {finalize, tap, catchError, EMPTY, Subscription} from 'rxjs';
import { TooltipModule } from 'primeng/tooltip';
import {NoaStatusUpdate} from '../../models/noa-status-update';
import {WebsocketService} from '../../services/websocket-service';
import { TranslocoDirective, TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { Quay } from '../../models/quay.model';
import { Store } from '@ngrx/store';
import { selectQuay } from '../../store/quays/quays.reducer';
import { IconComponent } from "../icon/icon.component";
import { selectExportColumn, selectNoaState } from '../../store/enums/enum.reducer';
import { ArrivalsTreeService, NoaTableData } from '../../services/arrivals-tree.service';
import { OverlayPanelModule } from 'primeng/overlaypanel';
import { ExportService } from '../../services/export.service';
import { selectDefaultExportColumns } from '../../store/serverConfig/serverConfig.reducer';
import { DialogModule } from 'primeng/dialog';
import { ListboxModule } from "primeng/listbox";

const STORAGE_SORTS_FILTERS_KEY = 'arrivalsSortsAndFilters';

@Component({
  selector: 'app-arrivals',
  standalone: true,
  imports: [
    LayoutWithHeaderComponent,
    AccordionModule,
    SelectButtonModule,
    SidebarModule,
    ToastModule,
    DatePipe,
    TreeTableModule,
    FormsModule,
    CalendarModule,
    MultiSelectModule,
    CheckboxModule,
    DropdownModule,
    NgStyle,
    InputTextModule,
    InputNumberModule,
    ReactiveFormsModule,
    DropdownModule,
    NoaDetailsComponent,
    TooltipModule,
    TranslocoDirective,
    TranslocoPipe,
    IconComponent,
    NgIf,
    OverlayPanelModule,
    DialogModule,
    ListboxModule
],
  templateUrl: './arrivals.component.html',
  styleUrls: ['./arrivals.component.scss'],
})
export class ArrivalsComponent implements OnInit, OnDestroy {
  private messageService = inject(MessageService);
  private router = inject(Router);
  private apiService = inject(NoaApiService);
  private authService = inject(AuthService);
  private websocketService = inject(WebsocketService);
  private translocoService = inject(TranslocoService); // Injecting the service initializes transloco before the component's ngOnInit, which allows translating text in ngOnInit
  private store = inject(Store);
  private datePipe = new DatePipe('en-US');
  private arrivalsTreeService = inject(ArrivalsTreeService);
  private exportService = inject(ExportService);

  subscriptions: Subscription[] = [];

  // state
  noaList: WritableSignal<NoaDTO[]> = signal([]);
  treeNodes = computed(() => this.arrivalsTreeService.noasToTreeNodes(this.noaList(), this.quays()));
  selectedNoa: NoaDTO | null = null;
  selectedEntry: EntryDTO | null = null;
  totalElements = 0;
  loading = false;
  quays: WritableSignal<Quay[]> = signal([]);

  // filtering
  dateRange: Date[] = [];
  dateRangeOptions = [
    { label: 'Last 7 Days', value: 'last7days' },
    { label: 'Last Month', value: 'lastMonth' },
    { label: 'Custom', value: 'custom' },
  ];

  selectedDateRange = 'last7days';
  criteria: NoaCriteriaDto = DEFAULT_NOA_CRITERIA;

  globalFilter = signal('');
  defaultSortOrder = -1;
  defaultSortField = 'update_date';

  allStates = signal<NoaState[]>([]);
  selectedStates = signal<NoaState[]>([]);

  // export
  allColumns = signal<string[]>([]);
  selectedColumns = signal<string[]>([]);
  exportColumnSelectionDialogVisible = false;
  downloadingExport = false;

  getNoaStateColor = getNoaStateColor;

  @ViewChild('table') 
  set tableLoaded(table: TreeTable) {
    if (table && !this.table) {
      table.filterGlobal(this.globalFilter(), 'contains');
    }

    this.table = table;
  }
  table: TreeTable | undefined;

  constructor() {
    this.loadNoaStates();
    this.handleNavigationToast();
    this.subscribeToNoaStatusUpdates();
    this.subscriptions.push(this.store.select(selectQuay).subscribe((quays) => this.quays.set(quays)));
    this.subscriptions.push(this.store.select(selectExportColumn).subscribe((columns) => this.allColumns.set(columns)));
    this.subscriptions.push(this.store.select(selectDefaultExportColumns).subscribe((defaultColumns) => this.selectedColumns.set(defaultColumns)));
    this.loadCriteria();
  }

  ngOnInit() {
    this.criteria.sortDirection = SortDirection.DESC;
  }

  ngOnDestroy() {
    this.subscriptions.forEach((sub) => sub.unsubscribe());
  }

  onDateRangeChange(event: any) {
    this.updateCriteriaDateRange(event.value);
    this.loadNoaList();
  }

  onDateRangeSelect() {
    this.selectedDateRange = 'custom';
    if (this.dateRange[0] != null && this.dateRange[1] != null) {
      this.criteria.dateFrom = this.dateRange[0];
      this.criteria.dateTo = this.dateRange[1];
      this.criteria.dateTo.setHours(23, 59);
      this.updateCustomDateRangeLabel();
      this.loadNoaList();
    }
  }

  private loadNoaStates() {
    this.subscriptions.push(this.store.select(selectNoaState).subscribe((states) => this.allStates.set(states)));
  }

  formatSelectedStates(states: string[] | null | undefined) {
    if (!states || states.length === 0) return this.translocoService.translate('arrivals.all');
    return states.map((state) => this.translocoService.translate(`states.name.${state}`)).join(', ');
  }

  filterStates() {
    this.criteria.states = this.selectedStates() || [];
    this.saveCriteria();
    this.loadNoaList();
  }

  loadNoaList(event?: any) {
    this.loading = true;
    if (event) {
      this.updateCriteriaFromEvent(event);
    }

    this.apiService
      .getNoaList(this.criteria)
      .pipe(
        tap((page) => {
          this.noaList.set(page.content);
          this.totalElements = page.totalElements;
        }),
        finalize(() => (this.loading = false))
      )
      .subscribe();

      this.saveCriteria();
  }

  private saveCriteria() {
    let sortsAndFilters = {
      criteria: this.criteria,
      selectedDateRange: this.selectedDateRange,
      dateRange: this.dateRange,
    };
    localStorage.setItem(STORAGE_SORTS_FILTERS_KEY, JSON.stringify(sortsAndFilters));
  }

  private loadDateRange(dateRange: any) {
    if (dateRange.length !== 2 || typeof dateRange[0] != 'string' || typeof dateRange[1] != 'string') {
      return;
    }

    let d1 = new Date(dateRange[0]).getTime();
    let d2 = new Date(dateRange[1]).getTime();

    if (d1 && d2 && d1 < d2) {
      this.dateRange = [new Date(d1), new Date(d2)];
      this.dateRange[1].setHours(23, 59);
    }
  }

  private loadCriteria() {
    try {
      let sortsAndFilters = JSON.parse(localStorage.getItem(STORAGE_SORTS_FILTERS_KEY)!);
      this.criteria = {...DEFAULT_NOA_CRITERIA, ...sortsAndFilters.criteria};

      if (this.dateRangeOptions.some((option) => option.value === sortsAndFilters.selectedDateRange)) {
        this.selectedDateRange = sortsAndFilters.selectedDateRange;
      }

      this.loadDateRange(sortsAndFilters.dateRange);
    } catch (ignored) {}

    this.selectedStates.set(this.criteria.states || []);

    this.updateCriteriaDateRange(this.selectedDateRange);
    if (this.selectedDateRange === 'custom' && this.dateRange.length === 2) {
      this.criteria.dateFrom = this.dateRange[0];
      this.criteria.dateTo = this.dateRange[1];
      this.updateCustomDateRangeLabel();
    }
    this.globalFilter.set(this.criteria.searchString);
    this.defaultSortField = this.criteria.sortBy.toLowerCase();
    this.defaultSortOrder = this.criteria.sortDirection === SortDirection.DESC ? -1 : 1;
  }

  selectNoa(node: TreeTableNode<NoaTableData> | TreeTableNode<NoaTableData>[] | null): void {
    this.selectedNoa = null;
    this.selectedEntry = null;

    if (!node || Array.isArray(node)) {
      return;
    }

    this.selectedNoa = this.noaList().find((n) => n.bid === node.data.noaBid) || null;
    if (node.data.isEntry) {
      this.selectedEntry = this.selectedNoa?.entries.find((e) => e.berthNumber === node.data.berthNumber) || null;
    }
  }

  exportToPdf() {
    alert('not implemented yet');
  }

  navigateToNoa(rowNode?: TreeTableNode<NoaTableData>) {
    if (!rowNode) {
      let entryNumber = this.selectedEntry ? this.selectedNoa?.entries.indexOf(this.selectedEntry) : undefined;
      if (entryNumber === -1) {
        entryNumber = undefined;
      }

      this.router.navigate(['/noa'], {
        queryParams: {
          bid: this.selectedNoa?.bid,
          entryNumber: entryNumber !== undefined ? entryNumber+1 : undefined,
        },
      });
    }
    else {
      this.router.navigate(['/noa'], {
        queryParams: {
          bid: rowNode.data.noaBid,
          entryNumber: rowNode.data.entryNumber,
        },
      });
    }
  }

  canEditEntry(entry: EntryDTO | null) {
    if (entry == null)
      entry = this.selectedNoa?.entries[0] || null;
    return entry != null && this.authService.canEditEntry(entry!);
  }

  private handleNavigationToast() {
    const navigation = this.router.getCurrentNavigation();
    const toast = navigation?.extras?.state?.['toast'];
    if (toast && toast.message && toast.severity) {
      setTimeout(
        () =>
          this.messageService.add({
            severity: toast.severity,
            summary: toast.message,
          }),
        10
      );
    }
  }

  private subscribeToNoaStatusUpdates() {
    this.websocketService.noaStatusUpdateObservable.subscribe((noaStatusUpdate: NoaStatusUpdate) => {
      this.loadNoaList();
    });
  }

  private updateCriteriaDateRange(value: string) {
    const today = new Date();
    if (value === 'last7days') {
      this.criteria.dateFrom = new Date(today.setDate(today.getDate() - 7));
      this.criteria.dateFrom.setHours(0, 0, 0, 0);
      this.criteria.dateTo = new Date();
      this.criteria.dateTo.setHours(23, 59, 59, 999);
    } else if (value === 'lastMonth') {
      this.criteria.dateFrom = new Date(today.setMonth(today.getMonth() - 1));
      this.criteria.dateFrom.setHours(0, 0, 0, 0);
      this.criteria.dateTo = new Date();
      this.criteria.dateTo.setHours(23, 59, 59, 999);
    }
  }

  private updateCustomDateRangeLabel() {
    const startDate = this.datePipe.transform(
      this.dateRange[0],
      'dd/MM/yyyy'
    );
    const endDate = this.datePipe.transform(this.dateRange[1], 'dd/MM/yyyy');
    const customLabel = `${startDate} - ${endDate}`;
    this.dateRangeOptions = this.dateRangeOptions.map((option) =>
      option.value === 'custom' ? { ...option, label: customLabel } : option
    );
  }

  private updateCriteriaFromEvent(event: any) {
    this.criteria.pageSize = event.rows;
    this.criteria.page = event.first / event.rows;
    this.criteria.searchString = event.globalFilter != null ? event.globalFilter : '';
    this.criteria.sortBy = event.sortField != undefined ? event.sortField.toUpperCase() : NoaSortBy.UPDATE_DATE;
    this.criteria.sortDirection = event.sortOrder == -1 ? SortDirection.DESC : SortDirection.ASC;
  }

  displayExportButton() {
    return this.authService.isPortStaff();
  }

  downloadSpreadsheet() {
    this.downloadingExport = true;

    this.exportService
      .downloadNoaExport(this.criteria, this.selectedColumns())
      .pipe(
        catchError(() => {
          this.messageService.add({
            severity: 'error',
            summary: this.translocoService.translate('arrivals.exportError'),
          });
          return EMPTY;
        }),
        finalize(() => (this.downloadingExport = false))
      )
      .subscribe();
  }
}
