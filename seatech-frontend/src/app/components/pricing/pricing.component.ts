import { Component, HostListener, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { LayoutWithHeaderComponent } from '../layout-with-header/layout-with-header.component';
import { TableModule } from 'primeng/table';
import { InputNumberModule } from 'primeng/inputnumber';
import { AbstractControl, FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { MultiSelectModule } from 'primeng/multiselect';
import { ToastModule } from 'primeng/toast';
import { ConfirmationService, MessageService } from 'primeng/api';
import { CostTypeDTO, CostTypeEditDTO, CostCategory, TranslationDTO, CostTypeCreationDTO, ALL_INTERVAL_NOA_FIELDS, CostTypeIntervalDTO, ShippingDueRulesDTO, ShippingDueRuleValueToCheck, CostTypeTag } from '../../models/cost-type.model';
import { TooltipModule } from 'primeng/tooltip';
import { SelectButtonModule } from 'primeng/selectbutton';
import { CalendarModule } from 'primeng/calendar';
import { DialogModule } from 'primeng/dialog';
import { ButtonModule } from 'primeng/button';
import { ComponentCanDeactivate } from '../../guards/pending-changes.guard';
import { CostTypeApiService } from '../../services/cost-type-api.service';
import { translate, TranslocoDirective, TranslocoPipe, TranslocoService } from '@jsverse/transloco';
import { finalize, Subscription } from 'rxjs';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { InputTextModule } from 'primeng/inputtext';
import { UnitValidators } from '../../validators/unit-validators';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { Quay } from '../../models/quay.model';
import { Store } from '@ngrx/store';
import { selectQuay } from '../../store/quays/quays.reducer';
import { selectCostCategory } from '../../store/enums/enum.reducer';
import { DropdownModule } from 'primeng/dropdown';
import { IntervalsTableComponent } from './intervals-table/intervals-table.component';
import { CompactIntervalsTableComponent } from './compact-intervals-table/compact-intervals-table.component';
import { ShippingDueRulesEditorComponent } from "./shipping-due-rules-editor/shipping-due-rules-editor.component";
import { getErrorMessage} from '../../utils/validation-utils';

interface Edit {
  quays: string[],
  price: number,
  date: Date,
  intervals: CostTypeIntervalDTO[] | null;
  intervalsValid: boolean;
  rules: ShippingDueRulesDTO | null;
}

interface Row {
  cost: CostTypeDTO,
  edit?: Edit,
}

@Component({
  selector: 'app-services',
  standalone: true,
  imports: [
    CommonModule,
    LayoutWithHeaderComponent,
    TableModule,
    InputNumberModule,
    FormsModule,
    MultiSelectModule,
    ToastModule,
    TooltipModule,
    SelectButtonModule,
    CalendarModule,
    DialogModule,
    ButtonModule,
    TranslocoDirective,
    TranslocoPipe,
    InputTextareaModule,
    InputTextModule,
    ReactiveFormsModule,
    ConfirmDialogModule,
    DropdownModule,
    IntervalsTableComponent,
    CompactIntervalsTableComponent,
    ShippingDueRulesEditorComponent
],
  providers: [ConfirmationService],
  templateUrl: './pricing.component.html',
  styleUrl: './pricing.component.scss',
})
export class PricingComponent implements OnInit, OnDestroy, ComponentCanDeactivate {
  private costTypeApiService = inject(CostTypeApiService);
  private store = inject(Store);
  private messageService = inject(MessageService);
  private translocoService = inject(TranslocoService);
  private formBuilder = inject(FormBuilder);
  private confirmationService = inject(ConfirmationService);

  ALL_INTERVAL_NOA_FIELDS = ALL_INTERVAL_NOA_FIELDS;

  availableTabs: CostCategory[] = [];
  selectedTab = signal(CostCategory.SERVICE);
  previousTab = signal(CostCategory.SERVICE);
  showDisabled = signal(false);

  loadingRows = signal(true);
  rows = signal<Row[]>([]);

  quays = signal<Quay[]>([]);

  cancelDialogVisible = signal(false);

  saveDialogVisible = signal(false);
  saving = signal(false);

  translateDialogVisible = signal(false);
  translateLoading = signal(false);
  translateData: {cost: CostTypeDTO, translations: TranslationDTO[]} | undefined;

  createDialogVisible = signal(false);
  createForm: FormGroup | undefined;
  createFormIntervals = signal<CostTypeIntervalDTO[]>([]);
  createFormIntervalsValid = signal(true);
  createFormShippingDueRules: ShippingDueRulesDTO = {perNoa: false, anyCondition: false, conditions: [], multipliers: []};

  editIntervalsDialogVisible = signal(false);
  editIntervalsRow = signal<Row | undefined>(undefined);

  editRulesDialogVisible = signal(false);
  editRulesRow = signal<Row | undefined>(undefined);

  minDate = new Date();

  subscription: Subscription | undefined;

  ngOnInit() {
    this.minDate.setHours(0, 0, 0, 0);

    this.fetchRows(this.selectedTab());
    this.initializeStoreConstants();
    this.subscription = this.translocoService.langChanges$.subscribe(this.updateCostTypesTranslations.bind(this));
  }

  private initializeStoreConstants() {
    this.store.select(selectQuay).subscribe((quays) => this.quays.set(quays));
    this.store.select(selectCostCategory).subscribe((categories) => {
      this.availableTabs = categories;
    });
  }

  ngOnDestroy() {
    if (this.subscription) {
      this.subscription.unsubscribe();
    }
  }

  @HostListener('window:beforeunload')
  canDeactivate(): boolean {
    return this.onlyEditing().length === 0;
  }

  changeTab() {
    if(this.canDeactivate()) {
      this.fetchRows(this.selectedTab());
      this.previousTab.set(this.selectedTab());
    }
    else {
      this.messageService.add({
        severity: 'warn',
        summary: translate('pricing.unsavedChangesSummary'),
        detail: translate('pricing.unsavedChangesDetail'),
      });
      setTimeout(() => this.selectedTab.set(this.previousTab()), 0);
    }
  }

  private fetchRows(category: CostCategory) {
    this.loadingRows.set(true);

    this.costTypeApiService.getCostTypes(category, !this.showDisabled())
      .pipe(finalize(() => this.loadingRows.set(false)))
      .subscribe({
        next: (data) => this.rows.set(data.map(cost => ({cost: cost}))),
        error: (e) => this.showLoadError(category, e),
      });
  }

  private updateCostTypesTranslations() {
    this.loadingRows.set(true);
    let category = this.selectedTab();

    let costs = this.rows().map(row => row.cost);

    this.costTypeApiService.updateTranslations(costs, category)
      .pipe(finalize(() => this.loadingRows.set(false)))
      .subscribe();
  }

  private showLoadError(category: CostCategory, e: any = null) {
    this.messageService.add({
      severity: 'error',
      summary: translate('pricing.loadError', {category: translate('pricing.' + category)}),
      detail: getErrorMessage(e),
    });
  }

  addEdit(row: Row) {
    if(row.edit !== undefined) return;

    let date = new Date();
    date.setHours(0, 0, 0, 0);
    if (row.cost.tag !== CostTypeTag.VARIABLE_ELECTRICITY) {
      // By default set the planned price update date to 30 days from now, except for
      // VARIABLE_ELECTRICITY costs, where it should be set to the current date
      date = new Date(date.getTime() + 30 * 24 * 60 * 60 * 1000);
    }
    let price = row.cost.price;
    let intervalsToCopy = row.cost.intervals;

    if(row.cost.plannedPriceUpdate) {
      date = new Date(row.cost.plannedPriceUpdate.date);
      price = row.cost.plannedPriceUpdate.price;
      intervalsToCopy = row.cost.plannedPriceUpdate.intervals;
    }

    let intervalsCopy = intervalsToCopy ? [...intervalsToCopy.map(interval => ({...interval}))] : null;
    let rulesCopy: ShippingDueRulesDTO = row.cost.shippingDueRules ? {
      perNoa: row.cost.shippingDueRules.perNoa,
      anyCondition: row.cost.shippingDueRules.anyCondition,
      conditions: row.cost.shippingDueRules.conditions.map(condition => ({...condition})),
      multipliers: row.cost.shippingDueRules.multipliers.map(multiplier => ({...multiplier})),
    } : {
      perNoa: false,
      anyCondition: false,
      conditions: [],
      multipliers: [],
    };

    row.edit = {
      quays: row.cost.quayBids,
      price: price,
      date: date,
      intervals: intervalsCopy,
      intervalsValid: true,
      rules: rulesCopy,
    };
  }

  cancelEdit(row: Row) {
    row.edit = undefined;
  }

  onlyEditing(): Row[] {
    return this.rows().filter(row => row.edit !== undefined);
  }

  onlyEdited(): Row[] {
    return this.onlyEditing().filter(row => 
      this.quaysChanged(row) || 
      this.priceChanged(row) || 
      this.dateChanged(row) ||
      this.intervalsChanged(row) || 
      this.perNoaChanged(row) ||
      this.conditionsChanged(row) ||
      this.multipliersChanged(row)
    );
  }

  showCancelDialog() {
    this.cancelDialogVisible.set(true);
  }

  showTranslationDialog(cost: CostTypeDTO) {
    this.translateDialogVisible.set(true);
    this.translateLoading.set(true);

    this.costTypeApiService.getTranslations(cost.bid)
      .pipe(finalize(() => this.translateLoading.set(false)))
      .subscribe({
        next: (translations) => this.translateData = {cost: cost, translations: translations},
        error: (e: any) => {
          this.translateData = undefined;
          this.translateDialogVisible.set(false);
          this.messageService.add({
            severity: 'error',
            summary: translate('pricing.loadTranslationsError'),
            detail: getErrorMessage(e),
          });
        }
      });
  }

  hideTranslateDialog() {
    this.translateDialogVisible.set(false);
  }

  saveTranslations() {
    if(this.translateData === undefined) return;

    this.translateLoading.set(true);

    this.costTypeApiService.saveTranslations(this.translateData.cost.bid, this.translateData.translations)
      .pipe(finalize(() => this.translateLoading.set(false)))
      .subscribe({
        next: () => {
          this.translateDialogVisible.set(false);
          this.messageService.add({
            severity: 'success',
            summary: translate('pricing.saveTranslationsSuccess'),
          });
          this.updateCostTypesTranslations();
        },
        error: (e: any) => {
          this.messageService.add({
            severity: 'error',
            summary: translate('pricing.saveTranslationsError'),
            detail: getErrorMessage(e),
          });
        }
      });
  }

  hideCancelDialog() {
    this.cancelDialogVisible.set(false);
  }

  cancelEdits() {
    this.cancelDialogVisible.set(false);
    this.rows().forEach(row => row.edit = undefined);
  }

  showSaveDialog() {
    this.saveDialogVisible.set(true);
  }

  hideSaveDialog() {
    this.saveDialogVisible.set(false);
  }

  showCreateDialog() {
    let unitValidator: (control: AbstractControl) => ValidationErrors | null;

    if (this.selectedTab() === CostCategory.SERVICE) {
      unitValidator = UnitValidators.unitString();
    } 
    else if (this.selectedTab() === CostCategory.COMMODITY_DUE) {
      unitValidator = UnitValidators.forcedUnitString(['ton']);
    }
    else { // SHIPPING_DUE
      unitValidator = UnitValidators.currencyString();
    }

    let fields: {[key: string]: any} = {
      intervalsNoaField: [null],
      price: [0, [
        Validators.required, 
        Validators.min(0)
      ]],
      unit: ['', [
        Validators.required, 
        unitValidator
      ]],
      quays: [[]],
    };

    for (let locale of this.translocoService.getAvailableLangs()) {
      fields[locale + 'Name'] = ['', [Validators.required]];
      fields[locale + 'Description'] = ['', [Validators.required]];
    }

    this.createForm = this.formBuilder.group(fields);
    this.createFormIntervals.set([{ from: null, to: null, price: 0 }]);
    this.createFormShippingDueRules = {perNoa: false, anyCondition: false, conditions: [], multipliers: []};
    this.createForm.get('unit')!.valueChanges.subscribe((value: string) => {
      const existingUnits = this.getExistingUnits();
      const currentUnits = value?.split('/').slice(1).map(name => name.trim()) || [];

      currentUnits.forEach(name => {
        if (!existingUnits.includes(name) && !this.createForm!.contains(`step_${name}`)) {
          this.createForm!.addControl(`step_${name}`, this.formBuilder.control(''));
          this.createForm!.addControl(`decimal_${name}`, this.formBuilder.control(3, [
            Validators.min(0),
            Validators.max(10)
          ]));
        }
      });

      Object.keys(this.createForm!.controls)
        .filter(key => key.startsWith('step_') || key.startsWith('decimal_'))
        .forEach(key => {
          const unitName = key.replace(/^step_|^decimal_/, '');
          if (!currentUnits.includes(unitName)) {
            this.createForm!.removeControl(`step_${unitName}`);
            this.createForm!.removeControl(`decimal_${unitName}`);
          }
        });
    });
    this.createDialogVisible.set(true);
  }

  getUnitErrorMessageKey(): string {
    switch (this.selectedTab()) {
      case CostCategory.SERVICE:
        return 'invalidUnits';
      case CostCategory.COMMODITY_DUE:
        return 'invalidCommodityUnit';
      case CostCategory.SHIPPING_DUE:
        return 'invalidCurrency';
    }
  }

  shouldShowIntervalsTable(): boolean {
    return !!this.createForm?.get('intervalsNoaField')?.value;
  }

  inputtedUnits(onlyNew = false): { name: string, stepSize: number, decimalPlaces: number }[] {
    if (this.createForm === undefined  || this.createForm.get('unit')?.invalid) return [];
    const input = this.createForm.get('unit')!.value;
    const existingUnits = this.getExistingUnits();
    const units = input.split('/').slice(1).map((name: string) => name.trim());

    return units
      .filter((name: any) => !onlyNew || !existingUnits.includes(name))
      .map((name: any) => ({
        name,
        stepSize: this.createForm!.get(`step_${name}`)?.value || 0,
        decimalPlaces: this.createForm!.get(`decimal_${name}`)?.value || 0,
      }));
  }

  inputtedCurrency(): string {
    if (this.createForm === undefined || this.createForm.get('unit')?.invalid) return '';
    const input = this.createForm.get('unit')!.value;
    return input.split('/')[0].trim();
  }

  createCostType() {
    if(this.createForm === undefined || this.createForm.invalid) return;

    let cf = this.createForm;

    let translations: TranslationDTO[] = this.translocoService.getAvailableLangs()
      .map(locale => ({
        name: cf.get(locale + 'Name')!.value,
        description: cf.get(locale + 'Description')!.value,
        locale: locale as string,
      }));

    let costType: CostTypeCreationDTO = {
      price: cf.get('price')!.value,
      currency: this.inputtedCurrency(),
      quayBids: cf.get('quays')!.value,
      type: this.selectedTab(),
      translations,
      units: this.inputtedUnits(),
      intervalsNoaField: cf.get('intervalsNoaField')!.value,
      intervals: this.shouldShowIntervalsTable() ? this.createFormIntervals() : null,
      shippingDueRules: this.selectedTab() === CostCategory.SHIPPING_DUE ? this.createFormShippingDueRules : null,
    };

    this.loadingRows.set(true);
    this.costTypeApiService.createCostType(costType)
      .pipe(finalize(() => this.loadingRows.set(false)))
      .subscribe({
        next: () => {
          this.hideCreateDialog();
          this.fetchRows(this.selectedTab());
          this.messageService.add({
            severity: 'success',
            summary: translate('pricing.createSuccess'),
          });
        },
        error: (e) => {
          this.messageService.add({
            severity: 'error',
            summary: translate('pricing.createError'),
            detail: getErrorMessage(e),
          })
        }
      });
  }

  hideCreateDialog() {
    this.createDialogVisible.set(false);
  }

  getLocales() {
    return this.translocoService.getAvailableLangs();
  }

  editIntervals(row: Row) {
    this.editIntervalsRow.set(row);
    this.editIntervalsDialogVisible.set(true);
  }

  saveEdits() {
    let edited: CostTypeEditDTO[] = this.onlyEdited().map(row => {
      let quaysChanged = this.quaysChanged(row);
      let priceChanged = this.priceChanged(row);
      let dateChanged = this.dateChanged(row);
      let intervalsChanged = this.intervalsChanged(row);
      let rulesChanged = this.perNoaChanged(row) || this.conditionsChanged(row) || this.multipliersChanged(row);

      return {
        bid: row.cost.bid,
        quayBids: quaysChanged ? row.edit!.quays : null,
        priceUpdate: priceChanged || intervalsChanged || dateChanged ? { 
          price: row.edit!.price, 
          date: row.edit!.date, 
          intervals: row.edit!.intervals 
        } : null,
        rules: rulesChanged ? row.edit!.rules : null,
      };
    });

    this.saving.set(true);
    this.costTypeApiService.updateCostTypes(edited).subscribe({
      next: this.updateSuccess.bind(this),
      error: this.updateError.bind(this),
    });
  }

  anyEditInvalid() {
    return this.rows().some(row => row.edit?.intervalsValid === false);
  }

  quayNames(bids: string[]) {
    let quayNames = this.quays().filter(q => bids.includes(q.bid)).map(q => q.name);
    return quayNames.length > 0 ? quayNames.join(', ') : '-';
  }

  private updateSuccess() {
    this.saving.set(false);
    this.saveDialogVisible.set(false);
    this.fetchRows(this.selectedTab());
    this.messageService.add({
      severity: 'success',
      summary: translate('pricing.updateSuccess'),
    });
  }

  private updateError(e: any = null) {
    this.saving.set(false);
    this.saveDialogVisible.set(false);
    this.messageService.add({
      severity: 'error',
      summary: translate('pricing.updateError'),
      detail: getErrorMessage(e),
    });
  }

  quaysChanged(row: Row): boolean {
    return row.cost.quayBids.length != row.edit?.quays.length || !row.cost.quayBids.every((q) => row.edit?.quays.includes(q));
  }

  priceChanged(row: Row): boolean {
    let reference = row.cost.plannedPriceUpdate ? row.cost.plannedPriceUpdate.price : row.cost.price;
    return row.edit?.price !== reference; 
  }

  dateChanged(row: Row): boolean {
    let reference = row.cost.plannedPriceUpdate ? new Date(row.cost.plannedPriceUpdate.date) : null;
    return reference != null && row.edit?.date.getTime() !== reference?.getTime();
  }

  intervalsChanged(row: Row): boolean {
    let referenceIntervals = row.cost.plannedPriceUpdate ? row.cost.plannedPriceUpdate.intervals : row.cost.intervals;
    
    // both are empty
    if ((referenceIntervals == null || referenceIntervals.length == 0) && (row.edit?.intervals == null || row.edit.intervals.length == 0)) {
      return false;
    }

    // one is null, the other is not
    if ((referenceIntervals == null || referenceIntervals.length == 0) || (row.edit?.intervals == null || row.edit.intervals.length == 0)) {
      return true;
    }

    // both are not null, compare intervals
    let intervalsDiffer = referenceIntervals.length !== row.edit.intervals.length ||
      referenceIntervals.some((interval, index) => {
        let editedInterval = row.edit!.intervals![index];
        return interval.from !== editedInterval.from ||
          interval.to !== editedInterval.to ||
          interval.price !== editedInterval.price;
      });

    return intervalsDiffer;
  }

  perNoaChanged(row: Row): boolean {
    return this.selectedTab() === CostCategory.SHIPPING_DUE && !!row.edit?.rules && row.cost.shippingDueRules?.perNoa !== row.edit.rules.perNoa;
  }

  conditionsChanged(row: Row): boolean {
    if (this.selectedTab() !== CostCategory.SHIPPING_DUE || !row.edit?.rules) return false;

    let referenceConditions = row.cost.shippingDueRules?.conditions || [];
    let editedConditions = row.edit.rules.conditions;

    return referenceConditions.length !== editedConditions.length ||
      referenceConditions.some((condition, index) => {
        let editedCondition = editedConditions[index];
        return condition.valueToCheck !== editedCondition.valueToCheck ||
          condition.numValueToCompare !== editedCondition.numValueToCompare ||
          condition.strValueToCompare !== editedCondition.strValueToCompare ||
          condition.operation !== editedCondition.operation;
      });
  }

  multipliersChanged(row: Row): boolean {
    if (this.selectedTab() !== CostCategory.SHIPPING_DUE || !row.edit?.rules) return false;

    let referenceMultipliers = row.cost.shippingDueRules?.multipliers || [];
    let editedMultipliers = row.edit.rules.multipliers;

    return referenceMultipliers.length !== editedMultipliers.length ||
      referenceMultipliers.some((multiplier, index) => {
        let editedMultiplier = editedMultipliers[index];
        return multiplier.valueToMultiplyBy !== editedMultiplier.valueToMultiplyBy ||
          multiplier.valueOffset !== editedMultiplier.valueOffset ||
          multiplier.valueMinimum !== editedMultiplier.valueMinimum;
      });
  }

  showToggleDisabledCostTypeConfirmation(cost: CostTypeDTO) {
    const disable = !cost.disabled;

    this.confirmationService.confirm({
      header: translate(disable ? 'pricing.disableConfirmHeader' : 'pricing.enableConfirmHeader'),
      message: translate(disable ? 'pricing.disableConfirm' : 'pricing.enableConfirm'),
      acceptLabel: translate('yes'),
      rejectLabel: translate('no'),
      accept: () => this.setCostTypeDisabled(cost, disable),
    });
  }

  private setCostTypeDisabled(cost: CostTypeDTO, disable: boolean) {
    this.loadingRows.set(true);
    this.costTypeApiService.setCostTypeDisabled(cost.bid, disable)
      .pipe(finalize(() => this.loadingRows.set(false)))
      .subscribe({
        next: () => {
          this.fetchRows(this.selectedTab());
          this.messageService.add({
            severity: 'success',
            summary: translate(disable ? 'pricing.disableSuccess' : 'pricing.enableSuccess'),
          });
        },
        error: (e: any) => {
          this.messageService.add({
            severity: 'error',
            summary: translate(disable ? 'pricing.disableError' : 'pricing.enableError'),
            detail: getErrorMessage(e),
          });
        }
      });
  }

  toggleShowDisabled() {
    this.showDisabled.set(!this.showDisabled());
    this.fetchRows(this.selectedTab());
  }

  onRowsReordered(event: any) {
    // The rows() array is automatically updated by the table component

    // Make sure the disabled rows are always at the end
    this.rows().sort((a, b) => (a.cost.disabled ? 1 : 0) - (b.cost.disabled ? 1 : 0));
    this.rows.set([...this.rows()]);

    // Get the new order
    let order = this.rows().filter(row => !row.cost.disabled).map(row => row.cost.bid);
    this.costTypeApiService.updateOrder(order).subscribe({
      error: (err) => this.messageService.add({
        severity: 'error',
        summary: translate('pricing.updateOrderError'),
        detail: getErrorMessage(err),
      })
    });
  }

  getExistingUnits(): string[] {
    return this.rows()
      .flatMap(row => row.cost.unit.split('/').slice(1).map(u => u.trim()))
      .filter(u => u);
  }

  describeConditions(shippingDueRules: ShippingDueRulesDTO | null): string {
    if (!shippingDueRules) return translate('pricing.noConditions');

    if (shippingDueRules.conditions.length === 0) {
      return translate(shippingDueRules.anyCondition ? 'pricing.never' : 'pricing.always');
    }

    let logicalOperation = translate(shippingDueRules.anyCondition ? 'pricing.or' : 'pricing.and');

    return shippingDueRules.conditions.map(c => {
      let valueToCheck = translate('pricing.conditionValue.' + c.valueToCheck);
      let operation = translate('pricing.conditionOperation.' + c.operation);
      let valueToCompare = c.valueToCheck == ShippingDueRuleValueToCheck.SHIP_TYPE 
          ? translate('shipType.' + c.strValueToCompare) 
          : c.numValueToCompare;

      return `${valueToCheck} ${operation} ${valueToCompare}`;
    }).join(" " + logicalOperation + " ");
  }

  describeMultipliers(shippingDueRules: ShippingDueRulesDTO | null): string {
    if (!shippingDueRules || shippingDueRules.multipliers.length === 0) return translate('pricing.noMultipliers');

    return shippingDueRules.multipliers.map(m => {
      let valueToMultiplyBy = translate('pricing.multiplierValue.' + m.valueToMultiplyBy);

      let text = `${valueToMultiplyBy}`;

      if (m.valueOffset > 0) {
        text += ` + ${m.valueOffset}`;
      }
      else if (m.valueOffset < 0) {
        text += ` - ${Math.abs(m.valueOffset)}`;
      }

      if (m.valueMinimum != 0) {
        text += ` (min ${m.valueMinimum})`;
      }

      return text;
    }).join(', ');
  }

  editRules(row: Row) {
    this.editRulesRow.set(row);
    this.editRulesDialogVisible.set(true);
  }
}
