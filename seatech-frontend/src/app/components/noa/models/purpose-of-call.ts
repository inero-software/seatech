import { AbstractControl } from "@angular/forms";

export enum PurposeOptions {
  LOADING = 'LOADING',
  DISCHARGING = 'DISCHARGING',
  DISCHARGING_AND_LOADING = 'DISCHARGING_AND_LOADING',
  OTHER = 'OTHER',
};

export const ALL_PURPOSE_OPTIONS = Object.values(PurposeOptions);
export const PURPOSE_TRANSLATION_KEYS = ALL_PURPOSE_OPTIONS
  .map(key => 'noa.shipDetails.purposeOptions.' + key);

export let allPurposeOptionsTranslations: { value: PurposeOptions, label: string }[] = [];

export function updatePurposeOfCallTranslations(translations: string[], purposeField: AbstractControl) {
  let purposeEnum = purposeOfCallToEnum(purposeField.value);

  allPurposeOptionsTranslations = ALL_PURPOSE_OPTIONS.map((key, index) => ({
    value: key,
    label: translations[index]
  }));
  
  if (!purposeEnum) {
    purposeEnum = purposeOfCallToEnum(purposeField.value);
  }
  
  if (purposeEnum) {
    let newText = purposeOfCallToTranslation(purposeEnum);

    if (newText && newText !== purposeField.value) {
      purposeField.setValue(newText);
    }
  }
}


export function purposeOfCallToEnum(textValue: string): PurposeOptions | undefined {
  return allPurposeOptionsTranslations.find(option => option.label === textValue || option.value == textValue)?.value;
}

export function purposeOfCallToTranslation(enumValue: PurposeOptions): string | undefined {
  return allPurposeOptionsTranslations.find(option => option.value === enumValue)?.label;
}