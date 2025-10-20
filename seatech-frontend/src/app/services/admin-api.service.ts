import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root'
})
export class AdminApiService {
  private httpClient = inject(HttpClient);
  private datePipe = new DatePipe('en-US');

  deleteAllNoas() {
    return this.httpClient.delete('/api/admin/delete-noas');
  }

  generateNoas(dateFrom: Date, dateTo: Date, count: number) {
    return this.httpClient.post('/api/admin/generate-noas', {
      dateFrom,
      dateTo,
      count
    });
  }

  simulateAisEvent(imo: string, eventType: string, date: Date) {
    date = new Date(date.getTime() + date.getTimezoneOffset()*60*1000); // local -> utc
    
    return this.httpClient.post('/api/admin/simulate-ais-event', {
      IMO: imo,
      EVENT: eventType,
      TIMESTAMP: this.datePipe.transform(date, 'yyyy-MM-dd HH:mm:ss') + ' UTC'
    });
  }
}
