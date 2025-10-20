import {RxStompConfig} from '@stomp/rx-stomp';
import SockJS from 'sockjs-client';

export function eventsRxStompConfig(accessToken: string): RxStompConfig {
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
    connectHeaders: {
      token: accessToken,
    },
    reconnectDelay: 200,

    debug: (msg: string): void => {
      console.log(new Date(), msg);
    }
  };
}
