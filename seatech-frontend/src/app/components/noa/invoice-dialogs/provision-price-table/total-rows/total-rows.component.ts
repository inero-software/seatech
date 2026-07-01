import { Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-total-rows',
  standalone: true,
  imports: [TranslocoDirective],
  templateUrl: './total-rows.component.html',
})
export class TotalRowsComponent {
  totals = input.required<{[currency: string]: string}>();

  Object = Object;
}
