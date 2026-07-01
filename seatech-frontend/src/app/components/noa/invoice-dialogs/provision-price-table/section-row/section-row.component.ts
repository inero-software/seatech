import { Component, input } from '@angular/core';

@Component({
  selector: 'app-section-row',
  standalone: true,
  imports: [],
  templateUrl: './section-row.component.html',
  styleUrls: ['./section-row.component.scss']
})
export class SectionRowComponent {
  text = input.required<string>();
  strong = input<boolean>();
}
