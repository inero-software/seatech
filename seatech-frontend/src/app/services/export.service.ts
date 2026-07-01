import { HttpClient, HttpResponse } from "@angular/common/http";
import { inject, Injectable } from "@angular/core";
import { NoaCriteriaDto } from "../models/noa.model";
import { map } from "rxjs/internal/operators/map";
import { DatePipe } from "@angular/common";

@Injectable({
  providedIn: 'root'
})
export class ExportService {
  private httpClient = inject(HttpClient);
  private datePipe = new DatePipe('en-US');

  downloadNoaExport(filter: NoaCriteriaDto, columns: string[]) {
    return this.httpClient.post(`/api/export/bulk`, { filter, columns }, {
      responseType: 'blob',
      observe: 'response',
    }).pipe(
      map((res: HttpResponse<Blob>) => {
        const blob = new Blob([res.body!], {type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'});
        const fromDate = this.datePipe.transform(filter.dateFrom, 'yyyy-MM-dd');
        const toDate = this.datePipe.transform(filter.dateTo, 'yyyy-MM-dd');
        const filename = `seatech-export-${fromDate}-to-${toDate}.xlsx`;

        const link = document.createElement('a');
        link.href = window.URL.createObjectURL(blob);
        link.download = filename;
        link.click();
        window.URL.revokeObjectURL(link.href);
      })
    );
  }
}
