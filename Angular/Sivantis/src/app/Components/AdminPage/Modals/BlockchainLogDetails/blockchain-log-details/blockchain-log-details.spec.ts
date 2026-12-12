import { ComponentFixture, TestBed } from '@angular/core/testing';

import { BlockchainLogDetails } from './blockchain-log-details';

describe('BlockchainLogDetails', () => {
  let component: BlockchainLogDetails;
  let fixture: ComponentFixture<BlockchainLogDetails>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BlockchainLogDetails],
    }).compileComponents();

    fixture = TestBed.createComponent(BlockchainLogDetails);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
