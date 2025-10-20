import { Component } from '@angular/core';
import { CardComponent } from './card/card.component';
import { RouterModule } from '@angular/router';
import { RolesAllowedDirective } from '../../directives/roles-allowed.directive';
import { TranslocoDirective } from '@jsverse/transloco';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CardComponent, RouterModule, RolesAllowedDirective, TranslocoDirective],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss',
})
export class SidebarComponent {}
