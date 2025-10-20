import { Component, input } from '@angular/core';
import { IconComponent } from "../../icon/icon.component";

@Component({
  selector: 'app-card',
  standalone: true,
  imports: [IconComponent],
  templateUrl: './card.component.html',
  styleUrl: './card.component.scss'
})
export class CardComponent {
  icon = input.required<string>();
  title = input.required<string>();
}
