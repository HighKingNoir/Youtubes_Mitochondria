import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EnableUserRedirect } from './enable-user-redirect';

describe('EnableUserRedirect', () => {
  let component: EnableUserRedirect;
  let fixture: ComponentFixture<EnableUserRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EnableUserRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(EnableUserRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
