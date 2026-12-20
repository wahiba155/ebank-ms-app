import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';

import { API_CONFIG } from '../config/api.config';
import { Account, AccountRequest } from '../models/account.model';
import { RequestState, RequestStatus } from '../models/request-state.model';
import { getHttpErrorMessage } from './http-error.util';

@Injectable({
  providedIn: 'root',
})
export class AccountService {
  private readonly http = inject(HttpClient);
  private readonly accountsUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.ebankServicePath}/accounts`;

  getAccounts(): Observable<RequestState<Account[]>> {
    return this.http.get<Account[]>(this.accountsUrl).pipe(
      map((accounts): RequestState<Account[]> => ({
        status: RequestStatus.SUCCESS,
        data: accounts,
      })),
      catchError((error: HttpErrorResponse): Observable<RequestState<Account[]>> =>
        of({
          status: RequestStatus.ERROR,
          errorMessage: getHttpErrorMessage(error),
        }),
      ),
    );
  }

  createAccount(account: AccountRequest): Observable<RequestState<Account>> {
    return this.http.post<Account>(this.accountsUrl, account).pipe(
      map((created): RequestState<Account> => ({
        status: RequestStatus.SUCCESS,
        data: created,
      })),
      catchError((error: HttpErrorResponse): Observable<RequestState<Account>> =>
        of({
          status: RequestStatus.ERROR,
          errorMessage: getHttpErrorMessage(error),
        }),
      ),
    );
  }
}
