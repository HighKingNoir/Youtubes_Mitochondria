import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ResolveReports } from './resolve-reports';

describe('ResolveReports', () => {
  let component: ResolveReports;
  let fixture: ComponentFixture<ResolveReports>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ResolveReports],
    }).compileComponents();

    fixture = TestBed.createComponent(ResolveReports);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
