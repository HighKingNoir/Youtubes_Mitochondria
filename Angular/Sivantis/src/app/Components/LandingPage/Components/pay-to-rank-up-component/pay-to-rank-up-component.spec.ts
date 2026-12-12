import { ComponentFixture, TestBed } from '@angular/core/testing';

import { PayToRankUpComponent } from './pay-to-rank-up-component';

describe('PayToRankUpComponent', () => {
  let component: PayToRankUpComponent;
  let fixture: ComponentFixture<PayToRankUpComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PayToRankUpComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PayToRankUpComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
