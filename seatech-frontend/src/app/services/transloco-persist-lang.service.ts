import { inject, Injectable } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { distinctUntilChanged } from 'rxjs';
import { AccountService } from './account.service';
import {TranslateService} from '@ngx-translate/core';
import {PrimeNGConfig} from 'primeng/api';

@Injectable({
  providedIn: 'root'
})
export class TranslocoPersistLangService {
  private translocoService = inject(TranslocoService);
  private accountService = inject(AccountService);
  private translateService = inject(TranslateService);
  private primengConfig = inject(PrimeNGConfig)

  init() {
    let locale = this.accountService.getUserLocale() || localStorage.getItem('locale');

    if (locale) {
      this.translocoService.setActiveLang(locale);
      this.translateService.setDefaultLang(locale);
    }

    this.translocoService.langChanges$.pipe(distinctUntilChanged()).subscribe(lang => {
      localStorage.setItem('locale', lang);
      this.translateService.use(lang)
      this.translateService.get(lang).subscribe(res => this.primengConfig.setTranslation(res))
      this.accountService.setUserLocale(lang).subscribe({
        next: () => {},
        error: () => console.error('Failed to save locale to server')
      });
    });
  }
}
