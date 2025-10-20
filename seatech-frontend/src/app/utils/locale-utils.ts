import { registerLocaleData } from '@angular/common';
import localeEn from '@angular/common/locales/en';
import localeDa from '@angular/common/locales/da';
import localePl from '@angular/common/locales/pl';

const localeDataMap: Record<string, any> = {
  en: localeEn,
  pl: localePl,
  da: localeDa,
};

export function registerCommonAngularLocales() {
  Object.entries(localeDataMap).forEach(([lang, localeData]) => {
    registerLocaleData(localeData, lang);
  });
}
