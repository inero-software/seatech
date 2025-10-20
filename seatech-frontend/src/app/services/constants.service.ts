import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Enums, Info } from '../models/constants.model';

@Injectable({
  providedIn: 'root'
})
export class ConstantsService {
  private httpClient = inject(HttpClient);

  getEnums(): Observable<Enums> {
    return this.httpClient.get<Enums>('/api/constants/enums');
  }
  
  getInfo(): Observable<Info> {
    return this.httpClient.get<Info>('/api/constants/info');
  }
}
