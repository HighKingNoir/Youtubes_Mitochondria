import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ForgotPasswordRedirect } from './forgot-password-redirect';

describe('ForgotPasswordRedirect', () => {
  let component: ForgotPasswordRedirect;
  let fixture: ComponentFixture<ForgotPasswordRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ForgotPasswordRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(ForgotPasswordRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
