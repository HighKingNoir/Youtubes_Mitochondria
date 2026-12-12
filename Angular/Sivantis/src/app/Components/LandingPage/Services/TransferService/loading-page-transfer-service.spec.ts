import { TestBed } from '@angular/core/testing';

import { LoadingPageTransferService } from './loading-page-transfer-service';

describe('LoadingPageTransferService', () => {
  let service: LoadingPageTransferService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(LoadingPageTransferService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
