import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EmailPopup } from './email-popup';

describe('EmailPopup', () => {
  let component: EmailPopup;
  let fixture: ComponentFixture<EmailPopup>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmailPopup],
    }).compileComponents();

    fixture = TestBed.createComponent(EmailPopup);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
