import { TestBed } from '@angular/core/testing';

import { ChannelServiceContract } from './channel-service-contract';

describe('ChannelServiceContract', () => {
  let service: ChannelServiceContract;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ChannelServiceContract);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
