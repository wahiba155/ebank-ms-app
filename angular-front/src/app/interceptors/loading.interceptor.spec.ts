import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { LoadingService } from '../services/loading.service';
import { loadingInterceptor } from './loading.interceptor';

describe('loadingInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let loadingService: LoadingService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([loadingInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    loadingService = TestBed.inject(LoadingService);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should enable loading during the request and disable it after the response', () => {
    expect(loadingService.isLoading()).toBe(false);

    let completed = false;
    http.get('/api/test').subscribe({ complete: () => (completed = true) });

    expect(loadingService.isLoading()).toBe(true);
    httpMock.expectOne('/api/test').flush({});

    expect(completed).toBe(true);
    expect(loadingService.isLoading()).toBe(false);
  });

  it('should disable loading when the request fails', () => {
    let failed = false;
    http.get('/api/test').subscribe({ error: () => (failed = true) });

    expect(loadingService.isLoading()).toBe(true);
    httpMock
      .expectOne('/api/test')
      .flush({ message: 'boom' }, { status: 500, statusText: 'Server Error' });

    expect(failed).toBe(true);
    expect(loadingService.isLoading()).toBe(false);
  });
});
