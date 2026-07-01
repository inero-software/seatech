import { Component, inject } from '@angular/core';
import { CardComponent } from './card/card.component';
import { Router, RouterModule } from '@angular/router';
import { RolesAllowedDirective } from '../../directives/roles-allowed.directive';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { environment } from "../../../environments/environment";

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CardComponent, RouterModule, RolesAllowedDirective, TranslocoDirective],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss',
})
export class SidebarComponent {
  private router = inject(Router);
  private translocoService = inject(TranslocoService);

  navigateToNoaForm() {
    if (this.isNoaPathActive()) {
      // Warn about unsaved changes
      if (!confirm(this.translocoService.translate('unsavedChangesWarning'))) {
        return;
      }
    }

    this.router.navigateByUrl('/noa');
  }

  isNoaPathActive(): boolean {
    return this.router.isActive('/noa', {paths: 'subset', queryParams: 'subset', fragment: 'ignored', matrixParams: 'ignored'});
  }

  navigateToPublicCalendar() {
    window.open('/public-calendar', '_blank');
  }

  protected readonly environment = environment;
}
