import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API_CONFIG } from '../config/api.config';
import { Account } from '../models/account.model';
import { RequestState, RequestStatus } from '../models/request-state.model';
import { AccountService } from './account.service';

describe('AccountService', () => {
  let service: AccountService;
  let httpMock: HttpTestingController;
  const accountsUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.ebankServicePath}/accounts`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AccountService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should map the accounts response to a SUCCESS state', () => {
    let result!: RequestState<Account[]>;
    const accounts: Account[] = [
      { id: 'uuid-1', balance: 3400, type: 'CURRENT-ACCOUNT', customerId: 1 },
    ];

    service.getAccounts().subscribe((state) => (result = state));

    const req = httpMock.expectOne(accountsUrl);
    expect(req.request.method).toBe('GET');
    req.flush(accounts);

    expect(result).toEqual({ status: RequestStatus.SUCCESS, data: accounts });
  });

  it('should map an HTTP error to an ERROR state', () => {
    let result!: RequestState<Account[]>;

    service.getAccounts().subscribe((state) => (result = state));

    httpMock
      .expectOne(accountsUrl)
      .flush({ message: 'Service indisponible' }, { status: 500, statusText: 'Server Error' });

    expect(result.status).toBe(RequestStatus.ERROR);
    expect(result.errorMessage).toContain('Service indisponible');
  });

  it('should POST a new account to the backend', () => {
    let result!: RequestState<Account>;
    const payload = { balance: 3400, type: 'CURRENT-ACCOUNT', customerId: 1 };
    const created: Account = { id: 'uuid-2', ...payload };

    service.createAccount(payload).subscribe((state) => (result = state));

    const req = httpMock.expectOne(accountsUrl);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush(created);

    expect(result).toEqual({ status: RequestStatus.SUCCESS, data: created });
  });
});
