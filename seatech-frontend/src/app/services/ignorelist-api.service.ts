import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import {ImoListItem} from '../models/imolist-model';

@Injectable({
  providedIn: 'root',
})
export class IgnorelistApiService {
  private httpClient = inject(HttpClient);

  listImos() {
    return this.httpClient.get('/api/ignorelist');
  }

  deleteImo(imo: string) {
    return this.httpClient.delete(`/api/ignorelist/${imo}`);
  }

  addImo(ignoredNoa: ImoListItem) {
    return this.httpClient.post('/api/ignorelist', ignoredNoa);
  }
}
