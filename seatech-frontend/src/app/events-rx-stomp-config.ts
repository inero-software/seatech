import {RxStomp, RxStompConfig} from '@stomp/rx-stomp';
import {ReconnectionTimeMode} from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import {KeycloakService} from 'keycloak-angular';

export function eventsRxStompConfig(keycloakService: KeycloakService): RxStompConfig {
  return {
    get brokerURL(): string {
      const currentProtocol: string = window.location.protocol;
      const currentHost: string = window.location.host;
      return currentProtocol + '//' + currentHost + '/api/socket';
    },

    webSocketFactory(): any {
      if (!this.brokerURL) {
        return null;
      }

      return new SockJS(this.brokerURL);
    },

    heartbeatIncoming: 0, // Typical value 0 - disabled
    heartbeatOutgoing: 20000, // Typical value 20000 - every 20 seconds

    beforeConnect: async (client: RxStomp): Promise<void> => {
      try {
        await keycloakService.updateToken();
      } catch (error) {
        console.warn('[STOMP] Keycloak token refresh failed before connect', error);
      }
      const token: string | undefined = keycloakService.getKeycloakInstance().token;
      client.stompClient.connectHeaders = token ? {token} : {};
    },

    reconnectDelay: 1000,
    reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
    maxReconnectDelay: 60000,

    debug: (msg: string): void => {
      console.log(new Date(), msg);
    }
  };
}
