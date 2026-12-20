import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';

import { API_CONFIG } from '../config/api.config';
import { Customer } from '../models/customer.model';
import { RequestState, RequestStatus } from '../models/request-state.model';
import { getHttpErrorMessage } from './http-error.util';

@Injectable({
  providedIn: 'root',
})
export class CustomerService {
  private readonly http = inject(HttpClient);
  private readonly customersUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.customerServicePath}/customers`;

  getCustomers(): Observable<RequestState<Customer[]>> {
    return this.http.get<Customer[]>(this.customersUrl).pipe(
      map((customers): RequestState<Customer[]> => ({
        status: RequestStatus.SUCCESS,
        data: customers,
      })),
      catchError((error: HttpErrorResponse): Observable<RequestState<Customer[]>> =>
        of({
          status: RequestStatus.ERROR,
          errorMessage: getHttpErrorMessage(error),
        }),
      ),
    );
  }
}
