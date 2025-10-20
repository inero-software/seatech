import {Component, inject, OnDestroy, OnInit} from '@angular/core';
import {RouterOutlet} from '@angular/router';
import {WebsocketService} from './services/websocket-service';
import { TranslocoPersistLangService } from './services/transloco-persist-lang.service';
import { Store } from '@ngrx/store';
import { AppState } from './store/app.reducer';
import { fetchEnums } from './store/enums/enum.actions';
import { fetchInfo } from './store/info/info.actions';
import { fetchQuays } from './store/quays/quays.actions';
import { KeycloakService } from 'keycloak-angular';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit, OnDestroy {
  translocoPersistLangService = inject(TranslocoPersistLangService);
  websocketService = inject(WebsocketService);
  store = inject(Store<AppState>)
  keycloakService = inject(KeycloakService);

  title: string = 'seatech-frontend';

  ngOnInit() {
    if (this.keycloakService.isLoggedIn()) {
      this.initalizeStore();
    }

    this.translocoPersistLangService.init();
    this.websocketService.setupWebsockets();
  }

  private initalizeStore() {
    this.store.dispatch(fetchEnums());
    this.store.dispatch(fetchInfo());
    this.store.dispatch(fetchQuays());
  }

  ngOnDestroy(): void {
    this.websocketService.tearDownWebsockets();
  }
}
