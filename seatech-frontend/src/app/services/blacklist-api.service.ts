import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import {ImoListItem} from '../models/imolist-model';

@Injectable({
  providedIn: 'root',
})
export class BlacklistApiService {
  private httpClient = inject(HttpClient);

  listImos() {
    return this.httpClient.get('/api/blacklist');
  }

  deleteImo(imo: string) {
    return this.httpClient.delete(`/api/blacklist/${imo}`);
  }

  addImo(blacklistedNoa: ImoListItem) {
    return this.httpClient.post('/api/blacklist', blacklistedNoa);
  }
}
