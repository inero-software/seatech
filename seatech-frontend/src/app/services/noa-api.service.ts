import {inject, Injectable} from '@angular/core';
import {NoaDTO, ShipForm} from '../components/noa/models/form-models';
import {HttpClient, HttpParams} from '@angular/common/http';
import {NoaCriteriaDto, NoaState, NoaWithChanges} from '../models/noa.model';
import { Observable, throwError, timeout } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class NoaApiService {
  private httpClient = inject(HttpClient);

  normalizeImo(imo: string): string {
    let trimmed = imo.trim();
    if (trimmed[0]==='I') {
      trimmed = trimmed.slice(trimmed.length - 7);
    }
    return trimmed;
  }

  getShipDataCompletion(imo: string): Observable<ShipForm> {
    let trimmed = this.normalizeImo(imo);

    return this.httpClient.get<ShipForm>(`/api/imo`, {params: {imo: trimmed}})
        .pipe(
          timeout({
            each: environment.imoAutocompleteTimeout,
            with: () => throwError(() => new Error("timeout"))
          })
        );
  }

  submitNoa(noa: NoaDTO) {
    noa.ship.imo = this.normalizeImo(noa.ship.imo);
    return this.httpClient.post('/api/noa', noa);
  }

  getNoaList(criteria: NoaCriteriaDto) {
    let params = new HttpParams()
      .set('dateFrom', criteria.dateFrom.toJSON())
      .set('dateTo', criteria.dateTo.toJSON())
      .set('searchString', criteria.searchString)
      .set('sortBy', criteria.sortBy)
      .set('sortDirection', criteria.sortDirection)
      .set('searchInCompany', criteria.searchInCompany.toString())
      .set('page', criteria.page.toString())
      .set('pageSize', criteria.pageSize.toString());

    criteria.states.forEach((state: NoaState) => {
      params = params.append('states', state);
    });
    return this.httpClient.get<{ content: NoaDTO[], totalElements: number }>('/api/noa/list', {params});
  }

  editNoa(noa: NoaDTO, entryBid: string | null) {
    noa.ship.imo = this.normalizeImo(noa.ship.imo);
    if (entryBid === null) {
      return this.addEntryToNoa(noa)
    }
    return this.httpClient.put(`/api/noa/${noa.bid}/${entryBid}`, noa);
  }

  addEntryToNoa(noa: NoaDTO) {
    return this.httpClient.put(`/api/noa/${noa.bid}`, noa);
  }

  getNoaRequest(noaBid: string) {
    return this.httpClient.get<NoaWithChanges>(`/api/noa/${noaBid}`);
  }

  rejectNoa(noa: NoaDTO, entryBid: string) {
    return this.httpClient.patch(`/api/noa/state/reject/${entryBid}`, noa);
  }

  changeState(bid: string, entryBid: string, state: NoaState) {
    return this.httpClient.patch(`/api/noa/state/${bid}/${entryBid}`, state);
  }

  assignIssuer(bid: string, userId: string, entryBid: string) {
    return this.httpClient.patch(`/api/noa/issuer/${bid}/${entryBid}`, userId);
  }

  removeNoa(bid: string) {
    return this.httpClient.delete(`/api/noa/${bid}`);
  }
}
