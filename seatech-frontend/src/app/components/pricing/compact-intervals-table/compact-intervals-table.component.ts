import { Component, input } from '@angular/core';
import { TranslocoDirective, TranslocoPipe } from '@jsverse/transloco';
import { NgFor } from '@angular/common';
import { CostTypeIntervalDTO, IntervalsNoaField } from '../../../models/cost-type.model';

@Component({
  selector: 'app-compact-intervals-table',
  standalone: true,
  imports: [TranslocoDirective, TranslocoPipe, NgFor],
  templateUrl: './compact-intervals-table.component.html',
  styleUrl: './compact-intervals-table.component.scss'
})
export class CompactIntervalsTableComponent {
  intervalsNoaField = input.required<IntervalsNoaField>();
  intervals = input.required<CostTypeIntervalDTO[]>();
  defaultPrice = input.required<number>();
  invalid = input<boolean>(false);
}
