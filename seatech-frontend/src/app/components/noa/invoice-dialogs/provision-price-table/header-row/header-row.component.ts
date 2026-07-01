import { Component } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-header-row',
  standalone: true,
  imports: [TranslocoDirective],
  templateUrl: './header-row.component.html',
})
export class HeaderRowComponent {}
