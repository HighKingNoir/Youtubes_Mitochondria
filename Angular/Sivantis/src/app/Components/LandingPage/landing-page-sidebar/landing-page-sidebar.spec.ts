import { ComponentFixture, TestBed } from '@angular/core/testing';

import { LandingPageSidebar } from './landing-page-sidebar';

describe('LandingPageSidebar', () => {
  let component: LandingPageSidebar;
  let fixture: ComponentFixture<LandingPageSidebar>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LandingPageSidebar],
    }).compileComponents();

    fixture = TestBed.createComponent(LandingPageSidebar);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
