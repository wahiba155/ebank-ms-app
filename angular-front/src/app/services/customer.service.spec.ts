import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_CONFIG } from '../config/api.config';
import { Customer } from '../models/customer.model';
import { RequestState, RequestStatus } from '../models/request-state.model';
import { CustomerService } from './customer.service';

describe('CustomerService', () => {
  let service: CustomerService;
  let httpMock: HttpTestingController;
  const customersUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.customerServicePath}/customers`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CustomerService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should map the customers response to a SUCCESS state', () => {
    let result!: RequestState<Customer[]>;
    const customers: Customer[] = [{ id: 1, name: 'Mohamed', email: 'mohamed@gmail.com' }];

    service.getCustomers().subscribe((state) => (result = state));

    const req = httpMock.expectOne(customersUrl);
    expect(req.request.method).toBe('GET');
    req.flush(customers);

    expect(result).toEqual({ status: RequestStatus.SUCCESS, data: customers });
  });

  it('should map an HTTP error to an ERROR state', () => {
    let result!: RequestState<Customer[]>;

    service.getCustomers().subscribe((state) => (result = state));

    httpMock
      .expectOne(customersUrl)
      .flush('Erreur serveur', { status: 503, statusText: 'Service Unavailable' });

    expect(result.status).toBe(RequestStatus.ERROR);
    expect(result.errorMessage).toBe('Erreur serveur');
  });
});
