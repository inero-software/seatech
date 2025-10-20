import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {Quay} from '../models/quay.model';
import {EntryDTO, NoaDTO} from '../components/noa/models/form-models';

@Injectable({
  providedIn: 'root'
})
export class QuayService {

  private apiUrl = '/api/quay';

  private httpClient = inject(HttpClient);

  getQuayOccupancy(id: string, startDate: Date, endDate: Date): Observable<NoaDTO[]> {
    startDate = new Date(startDate.setHours(1, 0));
    endDate = new Date(endDate.setHours(24, 59));

    let params = new HttpParams()
        .set('startDate', startDate.toISOString())
        .set('endDate', endDate.toISOString());
    return this.httpClient.get<NoaDTO[]>(`${this.apiUrl}/${id}/occupancy`, {params});
  }

  getFittingQuays(entry: EntryDTO) {
    return this.httpClient.post<{ quays: Quay[], bollards: number[] }>(`${this.apiUrl}/available-quays`, entry);
  }

  getQuays(): Observable<Quay[]> {
    return this.httpClient.get<Quay[]>(this.apiUrl);
  }
}
