import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { CompanyDTO } from '../models/company-model';

@Injectable({
  providedIn: 'root'
})
export class CompanyApiService {
  private httpClient = inject(HttpClient);

  listCompanies() {
    return this.httpClient.get('/api/company');
  }

  deleteCompany(bid: string) {
    return this.httpClient.delete(`/api/company/${bid}`);
  }

  addCompany(name: string, emailAddress: string | null) {
    return this.httpClient.post('/api/company', { name, emailAddress });
  }

  updateCompany(company: CompanyDTO) {
    return this.httpClient.put(`/api/company`, company);
  }
}
