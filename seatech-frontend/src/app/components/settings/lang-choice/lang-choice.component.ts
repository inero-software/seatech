import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslocoService } from '@jsverse/transloco';
import { DropdownChangeEvent, DropdownModule } from 'primeng/dropdown';

@Component({
  selector: 'app-lang-choice',
  standalone: true,
  imports: [DropdownModule, FormsModule],
  templateUrl: './lang-choice.component.html',
  styleUrl: './lang-choice.component.scss'
})
export class LangChoiceComponent implements OnInit {
  private translocoService = inject(TranslocoService);
  value = signal('');

  ngOnInit() {
    this.value.set(this.translocoService.getActiveLang().toUpperCase());
  }

  availableLanguages() {
    return this.translocoService.getAvailableLangs().map(lang => (lang as string).toUpperCase());
  }

  selectLanguage(event: DropdownChangeEvent) {
    this.translocoService.setActiveLang(event.value.toLowerCase());
  }
}
