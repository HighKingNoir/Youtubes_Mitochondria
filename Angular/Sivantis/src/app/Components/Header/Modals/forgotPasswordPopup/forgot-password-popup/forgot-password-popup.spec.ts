import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ForgotPasswordPopup } from './forgot-password-popup';

describe('ForgotPasswordPopup', () => {
  let component: ForgotPasswordPopup;
  let fixture: ComponentFixture<ForgotPasswordPopup>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ForgotPasswordPopup],
    }).compileComponents();

    fixture = TestBed.createComponent(ForgotPasswordPopup);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
