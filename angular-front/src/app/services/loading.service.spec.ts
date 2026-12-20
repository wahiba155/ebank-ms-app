import { TestBed } from '@angular/core/testing';

import { LoadingService } from './loading.service';

describe('LoadingService', () => {
  let service: LoadingService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(LoadingService);
  });

  it('should start with loading disabled', () => {
    expect(service.isLoading()).toBe(false);
  });

  it('should update loading state with setLoading', () => {
    service.setLoading(true);
    expect(service.isLoading()).toBe(true);

    service.setLoading(false);
    expect(service.isLoading()).toBe(false);
  });
});
