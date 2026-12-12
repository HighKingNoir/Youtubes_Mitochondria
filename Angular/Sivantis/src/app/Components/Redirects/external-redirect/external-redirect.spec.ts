import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ExternalRedirect } from './external-redirect';

describe('ExternalRedirect', () => {
  let component: ExternalRedirect;
  let fixture: ComponentFixture<ExternalRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExternalRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(ExternalRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
