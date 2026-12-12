import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WarchestWithdrawal } from './warchest-withdrawal';

describe('WarchestWithdrawal', () => {
  let component: WarchestWithdrawal;
  let fixture: ComponentFixture<WarchestWithdrawal>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WarchestWithdrawal],
    }).compileComponents();

    fixture = TestBed.createComponent(WarchestWithdrawal);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
