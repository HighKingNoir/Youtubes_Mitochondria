import { ComponentFixture, TestBed } from '@angular/core/testing';

import { FundChannel } from './fund-channel';

describe('FundChannel', () => {
  let component: FundChannel;
  let fixture: ComponentFixture<FundChannel>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FundChannel],
    }).compileComponents();

    fixture = TestBed.createComponent(FundChannel);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
