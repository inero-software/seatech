import {
  AbstractControl,
  ValidationErrors,
  ValidatorFn,
} from '@angular/forms';

export class DateValidators {
  static earlierThan(earlier: string, later: string, errorName: string = 'earlierThan'): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      let earlierDate = control.get(earlier)!.value;
      let laterDate = control.get(later)!.value;
      if (earlierDate instanceof Date && laterDate instanceof Date) {
        return earlierDate.getTime() < laterDate.getTime()
          ? null
          : { [errorName]: true };
      }
      return null;
    };
  }
}
