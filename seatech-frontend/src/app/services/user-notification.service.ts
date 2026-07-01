import {inject, Injectable} from '@angular/core';
import {NoaStatusUpdate} from '../models/noa-status-update';
import { Subscription } from 'rxjs';
import {WebsocketService} from './websocket-service';
import {HttpClient} from '@angular/common/http';
import { KeycloakService } from "keycloak-angular";

@Injectable({
  providedIn: 'root'
})
export class UserNotificationService {
  private noaStatusUpdateSubscription: Subscription | null = null;
  private websocketService: WebsocketService = inject(WebsocketService);
  private keycloakService: KeycloakService = inject(KeycloakService);
  http: HttpClient = inject(HttpClient);
  noaNotifications: NoaStatusUpdate[] = [];

  constructor() {
    if (this.keycloakService.isLoggedIn()) {
      this.getNotifications().subscribe((notifications: NoaStatusUpdate[]) => {
        this.noaNotifications = notifications;
      });
      this.noaStatusUpdateSubscription = this.websocketService.noaStatusUpdateObservable.subscribe((noaStatusUpdate: NoaStatusUpdate) => {
        this.addNotification(noaStatusUpdate);
      });
    }
  }

  getNoaStateNotifications() {
    return this.noaNotifications;
  }

  addNotification(noti: any) {
    this.noaNotifications.unshift(noti)
  }

  removeNotification(noti: any) {
    this.noaNotifications.splice(this.noaNotifications.indexOf(noti), 1)
    this.markNotificationAsRead(noti.id);
  }

  markNotificationAsRead(id: number) {
    if (id !== undefined && id !== null)
      this.http.post(`/api/notifications/${id}/read`, {}).subscribe();
  }

  getNotifications() {
    return this.http.get<NoaStatusUpdate[]>('/api/notifications');
  }

  removeNotificationIfExists(noaBid: string) {
    this.getNoaStateNotifications().filter(notification => notification.noaBid === noaBid)
      .forEach(notification => {
      this.removeNotification(notification);
      this.markNotificationAsRead(notification.id);
    });
  }

  filterLatestNotifications() {
    const uniqueNotifications = new Map<string | number, NoaStatusUpdate>();
    this.noaNotifications.forEach(notification => {
      const key = notification.noaBid ?? notification.id;
      uniqueNotifications.set(key, notification);
    });
    return Array.from(uniqueNotifications.values());
  }
}
