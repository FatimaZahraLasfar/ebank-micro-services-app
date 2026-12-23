import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CreditRequest,
  CreditRequestPayload,
  CreditDecisionPayload,
  AdvisorStatistics,
  CreditFilters
} from '../model/credit.model';

@Injectable({
  providedIn: 'root'
})
export class CreditService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:9999/CREDIT-SERVICE/api/credits';

  submitRequest(payload: CreditRequestPayload): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.apiUrl, payload);
  }

  getMyRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.apiUrl}/my`);
  }

  getAdvisorRequests(filters: CreditFilters = {}): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(
      `${this.apiUrl}/advisor/requests`,
      { params: this.buildParams(filters) }
    );
  }

  getAdvisorStatistics(filters: CreditFilters = {}): Observable<AdvisorStatistics> {
    return this.http.get<AdvisorStatistics>(
      `${this.apiUrl}/advisor/statistics`,
      { params: this.buildParams(filters) }
    );
  }

  acceptRequest(
    reference: string,
    payload: CreditDecisionPayload
  ): Observable<CreditRequest> {
    return this.http.put<CreditRequest>(
      `${this.apiUrl}/${encodeURIComponent(reference)}/accept`,
      payload
    );
  }

  rejectRequest(
    reference: string,
    payload: CreditDecisionPayload
  ): Observable<CreditRequest> {
    return this.http.put<CreditRequest>(
      `${this.apiUrl}/${encodeURIComponent(reference)}/reject`,
      payload
    );
  }

  private buildParams(filters: CreditFilters): HttpParams {
    let params = new HttpParams();

    Object.entries(filters).forEach(([key, value]) => {
      if (value) {
        params = params.set(key, value);
      }
    });

    return params;
  }
}
