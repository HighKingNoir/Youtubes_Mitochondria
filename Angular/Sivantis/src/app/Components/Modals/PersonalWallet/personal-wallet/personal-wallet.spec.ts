import { ComponentFixture, TestBed } from '@angular/core/testing';

import { PersonalWallet } from './personal-wallet';

describe('PersonalWallet', () => {
  let component: PersonalWallet;
  let fixture: ComponentFixture<PersonalWallet>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PersonalWallet],
    }).compileComponents();

    fixture = TestBed.createComponent(PersonalWallet);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
