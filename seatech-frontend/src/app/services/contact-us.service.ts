import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { ContactUsRequest } from '../models/contact-us-request.model';

@Injectable({
  providedIn: 'root'
})
export class ContactUsService {
  private httpClient = inject(HttpClient);

  contactUs(request: ContactUsRequest) {
    return this.httpClient.post('/api/contact-us', request);
  }
}
