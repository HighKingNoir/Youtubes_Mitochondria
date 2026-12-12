import { ComponentFixture, TestBed } from '@angular/core/testing';

import { RefundContent } from './refund-content';

describe('RefundContent', () => {
  let component: RefundContent;
  let fixture: ComponentFixture<RefundContent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RefundContent],
    }).compileComponents();

    fixture = TestBed.createComponent(RefundContent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
