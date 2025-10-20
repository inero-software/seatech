import { Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslocoDirective, TranslocoPipe } from '@jsverse/transloco';
import { ButtonModule } from 'primeng/button';
import { DropdownModule } from 'primeng/dropdown';
import { InputNumberModule } from 'primeng/inputnumber';
import { SelectButtonModule } from 'primeng/selectbutton';
import { TableModule } from 'primeng/table';
import { ALL_SHIPPING_DUE_RULES_OPERATIONS, ALL_SHIPPING_DUE_RULES_VALUE_TO_CHECK, ALL_SHIPPING_DUE_RULES_VALUE_TO_MULTIPLY, ShippingDueRuleOperation, ShippingDueRulesConditionDTO, ShippingDueRulesDTO, ShippingDueRuleValueToCheck, ShippingDueRuleValueToMultiply } from '../../../models/cost-type.model';
import { TooltipModule } from 'primeng/tooltip';
import { ALL_SHIP_TYPES, ShipType } from '../../noa/models/form-models';

@Component({
  selector: 'app-shipping-due-rules-editor',
  standalone: true,
  imports: [SelectButtonModule, InputNumberModule, FormsModule, TranslocoDirective, TableModule, DropdownModule, ButtonModule, TooltipModule, TranslocoPipe],
  templateUrl: './shipping-due-rules-editor.component.html',
  styleUrl: './shipping-due-rules-editor.component.scss'
})
export class ShippingDueRulesEditorComponent {
  rules = input.required<ShippingDueRulesDTO>();
  rulesChange = output<ShippingDueRulesDTO>();

  ALL_SHIP_TYPES = ALL_SHIP_TYPES;
  ALL_SHIPPING_DUE_RULES_VALUE_TO_CHECK = ALL_SHIPPING_DUE_RULES_VALUE_TO_CHECK;
  ALL_SHIPPING_DUE_RULES_OPERATIONS = ALL_SHIPPING_DUE_RULES_OPERATIONS;
  ALL_SHIPPING_DUE_RULES_VALUE_TO_MULTIPLY = ALL_SHIPPING_DUE_RULES_VALUE_TO_MULTIPLY;
  
  addRuleCondition() {
    this.rules().conditions.push({
      operation: ShippingDueRuleOperation.GREATER_THAN_OR_EQUAL,
      valueToCheck: ShippingDueRuleValueToCheck.DAYS,
      numValueToCompare: 0,
      strValueToCompare: null,
    });
    this.rulesChange.emit(this.rules());
  }

  removeRuleCondition(index: number) {
    this.rules().conditions.splice(index, 1);
    this.rulesChange.emit(this.rules());
  }

  addRuleMultiplier() {
    this.rules().multipliers.push({
      valueToMultiplyBy: ShippingDueRuleValueToMultiply.GT,
      valueOffset: 0,
      valueMinimum: 0,
    });
    this.rulesChange.emit(this.rules());
  }

  removeRuleMultiplier(index: number) {
    this.rules().multipliers.splice(index, 1);
    this.rulesChange.emit(this.rules());
  }

  emitChange() {
    this.rulesChange.emit(this.rules());
  }

  valueToCheckChanged(condition: ShippingDueRulesConditionDTO) {
    if (condition.valueToCheck === ShippingDueRuleValueToCheck.SHIP_TYPE) {
      condition.numValueToCompare = null;
      condition.strValueToCompare = ShipType.COMMODITY;
      condition.operation = ShippingDueRuleOperation.EQUAL;
    }
    else {
      condition.numValueToCompare = 0;
      condition.strValueToCompare = null;
    }

    this.emitChange();
  }
}
