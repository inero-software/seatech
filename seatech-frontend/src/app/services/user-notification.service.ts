import {inject, Injectable} from '@angular/core';
import {NoaStatusUpdate} from '../models/noa-status-update';
import {Subscription} from 'rxjs';
import {WebsocketService} from './websocket-service';
import {HttpClient} from '@angular/common/http';

@Injectable({
  providedIn: 'root'
})
export class UserNotificationService {
  private noaStatusUpdateSubscription: Subscription | null = null;
  private websocketService: WebsocketService = inject(WebsocketService);
  http: HttpClient = inject(HttpClient);
  noaNotifications: NoaStatusUpdate[] = [];

  constructor() {
    this.getNotifications().subscribe((notifications: NoaStatusUpdate[]) => {
      this.noaNotifications = notifications;
    });
    this.noaStatusUpdateSubscription = this.websocketService.noaStatusUpdateObservable.subscribe((noaStatusUpdate: NoaStatusUpdate) => {
      this.addNotification(noaStatusUpdate);
    });
  }

  getNoaStateNotifications() {
    return this.noaNotifications;
  }

  addNotification(noti: any) {
    this.noaNotifications.push(noti)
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
    const uniqueNotifications = new Map<string, NoaStatusUpdate>();
    this.noaNotifications.forEach(notification => {
      uniqueNotifications.set(notification.noaBid, notification);
    });
    return Array.from(uniqueNotifications.values());
  }
}
