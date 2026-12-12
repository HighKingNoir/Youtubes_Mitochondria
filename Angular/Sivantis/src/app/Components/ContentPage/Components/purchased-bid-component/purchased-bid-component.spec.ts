import { ComponentFixture, TestBed } from '@angular/core/testing';

import { PurchasedBidComponent } from './purchased-bid-component';

describe('PurchasedBidComponent', () => {
  let component: PurchasedBidComponent;
  let fixture: ComponentFixture<PurchasedBidComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PurchasedBidComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PurchasedBidComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
