import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Store } from '@ngrx/store';
import { KeycloakService } from 'keycloak-angular';
import { MessageService } from 'primeng/api';
import { ToastModule } from 'primeng/toast';
import { TranslocoPersistLangService } from './services/transloco-persist-lang.service';
import { WebsocketService } from './services/websocket-service';
import { AppState } from './store/app.reducer';
import { fetchEnums } from './store/enums/enum.actions';
import { fetchServerConfig } from './store/serverConfig/serverConfig.actions';
import { fetchQuays } from './store/quays/quays.actions';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, ToastModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit, OnDestroy {
  translocoPersistLangService = inject(TranslocoPersistLangService);
  websocketService = inject(WebsocketService);
  store = inject(Store<AppState>)
  keycloakService = inject(KeycloakService);
  messageService = inject(MessageService);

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
    this.store.dispatch(fetchServerConfig());
    this.store.dispatch(fetchQuays());
  }

  ngOnDestroy(): void {
    this.websocketService.tearDownWebsockets();
  }
}
