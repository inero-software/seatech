import { inject, Injectable } from '@angular/core';
import {
  CostTypeDTO,
  CostTypeEditDTO,
  CostCategory,
  TranslationDTO,
  CostTypeCreationDTO,
  UnitDTO
} from '../models/cost-type.model';
import { HttpClient } from '@angular/common/http';
import { TranslocoService } from '@jsverse/transloco';
import { tap } from 'rxjs';
import { updateCostTypeTranslations } from '../utils/object-utils';

@Injectable({
  providedIn: 'root'
})
export class CostTypeApiService {
  private readonly translocoService = inject(TranslocoService);
  private readonly httpClient = inject(HttpClient);

  getCostTypes(category: CostCategory | undefined = undefined, excludeDisabled: boolean = false, bid: string | undefined = undefined) {
    let locale = this.translocoService.getActiveLang();
    let params: any = { locale, excludeDisabled };
    if(category) params.category = category;
    if(bid) params.noaBid = bid;

    return this.httpClient.get<CostTypeDTO[]>('/api/cost-type', { params });
  }

  updateCostTypes(edits: CostTypeEditDTO[]) {
    return this.httpClient.put(`/api/cost-type`, edits);
  }

  updateTranslations(costTypes: CostTypeDTO[], category: CostCategory | undefined = undefined) {
    return this.getCostTypes(category).pipe(tap(
      (sourceCostTypes) => updateCostTypeTranslations(sourceCostTypes, costTypes)
    ));
  }

  getTranslations(bid: String) {
    return this.httpClient.get<TranslationDTO[]>(`/api/cost-type/${bid}/translations`);
  }

  saveTranslations(bid: String, translations: TranslationDTO[]) {
    return this.httpClient.put(`/api/cost-type/${bid}/translations`, translations);
  }

  createCostType(costType: CostTypeCreationDTO) {
    return this.httpClient.post(`/api/cost-type`, costType);
  }

  setCostTypeDisabled(bid: String, disable: boolean) {
    return this.httpClient.put(`/api/cost-type/${bid}/disabled`, disable);
  }

  updateOrder(bids: String[]) {
    return this.httpClient.post(`/api/cost-type/order`, bids);
  }

  getUnits() {
    return this.httpClient.get<UnitDTO[]>(`/api/cost-type/units`);
  }
}
