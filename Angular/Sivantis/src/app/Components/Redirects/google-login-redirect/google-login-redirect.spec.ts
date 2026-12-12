import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GoogleLoginRedirect } from './google-login-redirect';

describe('GoogleLoginRedirect', () => {
  let component: GoogleLoginRedirect;
  let fixture: ComponentFixture<GoogleLoginRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GoogleLoginRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(GoogleLoginRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
