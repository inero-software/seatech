import { Injectable } from '@angular/core';
import { Subject } from 'rxjs';
import { eventsRxStompConfig } from '../events-rx-stomp-config';
import { KeycloakService } from 'keycloak-angular';
import { NoaStatusUpdate } from '../models/noa-status-update';
import {RxStompService} from './rx-stomp.service';
import {RxStompConfig} from '@stomp/rx-stomp';

@Injectable({
  providedIn: 'root',
})
export class WebsocketService {
  token?: string;

  private noaStatusUpdate: Subject<NoaStatusUpdate> =
    new Subject<NoaStatusUpdate>();

  constructor(private rxStompService: RxStompService,
              private keycloakService: KeycloakService) {
    this.token = this.keycloakService.getKeycloakInstance().token;
    this.rxStompService
      .watch('/user/queue/noa-status-update')
      .subscribe((message: any): void => {
        console.log('Received message:');
        if (!message) {
          return;
        }
        const statusUpdate: NoaStatusUpdate = JSON.parse(
          message.body
        ) as NoaStatusUpdate;
        this.noaStatusUpdate.next(statusUpdate);
      });
  }

  public setupWebsockets(): void {
    if (!this.token) {
      return;
    }
    const stompConfig: RxStompConfig = eventsRxStompConfig(this.token);
    this.rxStompService.configure(stompConfig);
    this.rxStompService.activate();
  }

  public tearDownWebsockets(): void {
    this.rxStompService.deactivate().then(
      () => console.log('Event service disconnected'),
      (reason: any) =>
        console.log(`Something bad happened during disconnect: ${reason}`)
    );
  }

  get noaStatusUpdateObservable(): Subject<NoaStatusUpdate> {
    return this.noaStatusUpdate;
  }
}
