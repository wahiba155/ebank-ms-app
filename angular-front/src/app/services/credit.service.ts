import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../config/api.config';
import { ClientNotification, Credit, CreditDashboard } from '../models/credit.model';

@Injectable({ providedIn: 'root' })
export class CreditService {
  private readonly http = inject(HttpClient);
  private readonly creditUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.creditServicePath}`;
  private readonly notificationUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.notificationServicePath}/notifications`;

  submit(amount: number, durationMonths: number): Observable<Credit> {
    return this.http.post<Credit>(`${this.creditUrl}/credits`, { amount, durationMonths });
  }

  mine(): Observable<Credit[]> {
    return this.http.get<Credit[]>(`${this.creditUrl}/credits/mine`);
  }

  all(from: string, to: string): Observable<Credit[]> {
    return this.http.get<Credit[]>(`${this.creditUrl}/credits`, { params: this.period(from, to) });
  }

  dashboard(from: string, to: string): Observable<CreditDashboard> {
    return this.http.get<CreditDashboard>(`${this.creditUrl}/credits/dashboard`, {
      params: this.period(from, to),
    });
  }

  decide(reference: string, accepted: boolean, reason: string): Observable<Credit> {
    return this.http.post<Credit>(`${this.creditUrl}/credits/${reference}/decision`, {
      accepted,
      reason,
    });
  }

  notifications(): Observable<ClientNotification[]> {
    return this.http.get<ClientNotification[]>(this.notificationUrl);
  }

  markSeen(id: number): Observable<void> {
    return this.http.post<void>(`${this.notificationUrl}/${id}/seen`, null);
  }

  telegramStatus(): Observable<{ linked: boolean }> {
    return this.http.get<{ linked: boolean }>(`${this.creditUrl}/telegram/link`);
  }

  telegramCode(): Observable<{ code: string; expiresAt: string }> {
    return this.http.post<{ code: string; expiresAt: string }>(
      `${this.creditUrl}/telegram/link-code`,
      null,
    );
  }

  private period(from: string, to: string): Record<string, string> {
    return { ...(from && { from }), ...(to && { to }) };
  }
}
