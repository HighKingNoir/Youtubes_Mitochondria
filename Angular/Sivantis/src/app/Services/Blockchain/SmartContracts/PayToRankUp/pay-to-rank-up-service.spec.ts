import { TestBed } from '@angular/core/testing';

import { PayToRankUpService } from './pay-to-rank-up-service';

describe('PayToRankUpService', () => {
  let service: PayToRankUpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PayToRankUpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
