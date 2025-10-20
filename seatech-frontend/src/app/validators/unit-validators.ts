import { AbstractControl, ValidationErrors } from "@angular/forms";

export class UnitValidators {
  static unitString() {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = control.value;
      if (!value || typeof value !== 'string') return null;
  
      // Starting with currency followed by zero or more "/{unit}"
      const regex = new RegExp(`^[A-Z]{3}(\/[a-zA-Z0-9]+)*$`);
      if (!regex.test(value.trim())) {
        return { unitString: true };
      }
      
      return null;
    }
  }

  static currencyString() {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = control.value;
      if (!value || typeof value !== 'string') return null;
  
      const regex = new RegExp(`^[A-Z]{3}$`);
      if (!regex.test(value.trim())) {
        return { unitString: true };
      }
      
      return null;
    }
  }
}