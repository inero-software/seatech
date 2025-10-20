import {Component, inject, input, OnDestroy, OnInit, output} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormGroup, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { CheckboxModule } from 'primeng/checkbox';
import { ButtonModule } from 'primeng/button';
import { toObservable } from '@angular/core/rxjs-interop';
import { Subscription } from 'rxjs';
import { Provision } from '../../../models/provision.model';
import { TooltipModule } from 'primeng/tooltip';
import { InputNumberModule } from 'primeng/inputnumber';
import { ListboxModule } from 'primeng/listbox';
import { CostPickerComponent } from '../cost-picker/cost-picker.component';
import {AuthService} from '../../../services/auth.service';
import { Quay } from '../../../models/quay.model';
import { DropdownModule } from 'primeng/dropdown';
import { TranslocoDirective, TranslocoPipe } from '@jsverse/transloco';
import { Store } from '@ngrx/store';
import { selectCargoOperations } from '../../../store/enums/enum.reducer';
import { CargoOperations } from '../../../models/noa.model';
import { CostTypeTag } from '../../../models/cost-type.model';

@Component({
  selector: 'app-services-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, InputTextareaModule, CheckboxModule, ButtonModule, ListboxModule, TooltipModule, InputNumberModule, FormsModule, CostPickerComponent, DropdownModule, TranslocoDirective, TranslocoPipe],
  templateUrl: './costs-form.component.html',
  styleUrl: './costs-form.component.scss'
})
export class CostsFormComponent implements OnInit, OnDestroy {
  authService = inject(AuthService);
  store = inject(Store);

  awaiting = input.required<boolean>();
  form = input.required<FormGroup>();
  formattedHistoricalDifferences = input.required<{ [berthNumber: string]: { [key: string]: { original: any; edited: any } } }>();
  quays = input.required<Quay[]>();
  readonly = input<boolean>(false);
  shipDataForm = input.required<FormGroup>();

  availableServices = input.required<Provision[]>();
  selectedServices = input.required<Provision[]>();
  selectedServicesChange = output<Provision[]>();
  automaticallyManagedServiceTags = input.required<CostTypeTag[]>();
  awaitingSub: Subscription;

  cargoOperationsOptions: CargoOperations[] = [];

  constructor() {
    this.awaitingSub = toObservable(this.awaiting).subscribe((value) => {
      value || this.readonly() ? this.form().disable() : this.form().enable();
    });
  }

  ngOnInit() {
    this.store.select(selectCargoOperations).subscribe((cargoOperations) => this.cargoOperationsOptions = cargoOperations);
  }

  ngOnDestroy() {
    this.awaitingSub.unsubscribe();
  }

  get fc() {
    return this.form().controls;
  }

  hasDifference(fieldName: string): boolean {
    return this.formattedHistoricalDifferences().hasOwnProperty(fieldName);
  }
}
