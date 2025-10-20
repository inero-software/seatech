import { NgIf, NgStyle } from '@angular/common';
import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import {
  TranslocoDirective,
  TranslocoPipe,
  TranslocoService,
} from '@jsverse/transloco';
import { ButtonModule } from 'primeng/button';
import { ListboxModule } from 'primeng/listbox';
import { OverlayPanelModule } from 'primeng/overlaypanel';
import { TooltipModule } from 'primeng/tooltip';
import { environment } from '../../../environments/environment';
import { NoaStatusUpdate } from '../../models/noa-status-update';
import { getNoaStateColor } from '../../models/noa.model';
import { AuthService } from '../../services/auth.service';
import { UserNotificationService } from '../../services/user-notification.service';
import { SettingsComponent } from '../settings/settings.component';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [
    ButtonModule,
    OverlayPanelModule,
    ListboxModule,
    NgIf,
    NgStyle,
    TranslocoPipe,
    TranslocoDirective,
    SettingsComponent,
    TooltipModule,
  ],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.scss',
})
export class NavbarComponent {
  userNotificationService: UserNotificationService = inject(
    UserNotificationService,
  );
  authService: AuthService = inject(AuthService);
  router: Router = inject(Router);
  translocoService = inject(TranslocoService);
  roles?: string[];

  public readonly portName = environment.portName;

  constructor() {
    this.roles = this.authService.getUserRolesSortedByPriority();
  }

  navigateToList(notification: NoaStatusUpdate) {
    if (notification?.noaBid) {
      this.userNotificationService.removeNotification(notification);
      this.router.navigate(['/noa'], {
        queryParams: { bid: notification!.noaBid },
      });
    }
  }

  removeNotification(event: any, notification: NoaStatusUpdate) {
    event.stopPropagation();
    this.userNotificationService.removeNotificationIfExists(
      notification.noaBid,
    );
  }

  async signOut() {
    await this.authService.signOut();
  }

  numberOfNotifications() {
    return this.userChatNotifications().length;
  }

  rolesTooltipText() {
    return this.roles
      ?.map((role) => this.translocoService.translate('roles.' + role))
      .join(', ');
  }

  userChatNotifications = (): NoaStatusUpdate[] =>
    this.userNotificationService.filterLatestNotifications();
  protected readonly getNoaStateColor = getNoaStateColor;
}
