import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_BASE_URL } from '../config/api.config';

export interface CashSalesTotal {
  currencyId: number;
  currency: string;
  count: number;
  total: number;
}

@Injectable({ providedIn: 'root' })
export class CashSalesService {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_BASE_URL);

  summary(month: string) {
    return this.http.get<CashSalesTotal[]>(`${this.api}/business/cash-sales/summary`, { params: { month } });
  }
}
