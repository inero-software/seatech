import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root'
})
export class DocumentApiService {
  private httpClient = inject(HttpClient);

  downloadDocument(documentBid: string) {
    return this.httpClient.get(`/api/documents/${documentBid}`, {
      responseType: 'blob',
      observe: 'response'
    });
  }
}
