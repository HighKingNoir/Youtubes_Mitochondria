import { TestBed } from '@angular/core/testing';

import { BatchExecutorService } from './batch-executor-service';

describe('BatchExecutorService', () => {
  let service: BatchExecutorService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(BatchExecutorService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
