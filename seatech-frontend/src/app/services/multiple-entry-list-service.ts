import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import {ImoListItem} from '../models/imolist-model';

@Injectable({
  providedIn: 'root',
})
export class MultipleEntryListService {
  private httpClient = inject(HttpClient);

  listImos() {
    return this.httpClient.get('/api/multiple-entry-list');
  }

  deleteImo(imo: string) {
    return this.httpClient.delete(`/api/multiple-entry-list/${imo}`);
  }

  addImo(multipleEntryList: ImoListItem) {
    return this.httpClient.post('/api/multiple-entry-list', multipleEntryList);
  }
}
