import { Signal } from '@angular/core';
import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { Provision } from '../models/provision.model';
import { allPurposeOptionsTranslations, PurposeOptions } from '../components/noa/models/purpose-of-call';

export function isImoValid(imo: string) {
  // "IMO {7 digits}" or "{7 digits}"
  const imoPattern = /^(?:IMO\s*)?[0-9]{7}$/i;
    
  if (!imoPattern.test(imo)) {
    return false;
  }
  
  // checksum validation
  // https://en.wikipedia.org/wiki/IMO_number#IMO_number_of_a_vessel
  const digits = imo.replace(/\D/g, '');
  const checkDigit = parseInt(digits[6]);
  let sum = 0;
  
  for (let i = 0; i < 6; i++) {
    sum += parseInt(digits[i]) * (7 - i);
  }
  
  return checkDigit === (sum % 10);
}

export class NoaValidators {
  static imo(control: AbstractControl): ValidationErrors | null {
    const value = control.value;
    if (!value) return null;
    
    if (!isImoValid(value)) {
      return { imoCheckDigit: true };
    }
    
    return null;
  }

  static bothOrNone(fieldName1: string, fieldName2: string): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      let field1 = control.get(fieldName1)!.value;
      let field2 = control.get(fieldName2)!.value;
      
      return !field1 && !field2 || field1 && field2 ? null : { bothOrNone: true };
    };
  }

  static purposeMatchesSelectedCommodities(selectedCommodities: Signal<Provision[]>): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      let purposeOfCall = control.get('purposeOfCall')!.value;

      let requiresCargo = 
        allPurposeOptionsTranslations
          .filter(option => option.value !== PurposeOptions.OTHER)
          .map(option => option.label)
          .includes(purposeOfCall);
        
      let hasCargo = selectedCommodities().length > 0;

      return requiresCargo && !hasCargo ? { purposeMatchesSelectedCommodities: true } : null;
    }
  }
}
