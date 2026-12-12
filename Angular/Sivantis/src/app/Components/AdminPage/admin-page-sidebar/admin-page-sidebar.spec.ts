import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AdminPageSidebar } from './admin-page-sidebar';

describe('AdminPageSidebar', () => {
  let component: AdminPageSidebar;
  let fixture: ComponentFixture<AdminPageSidebar>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminPageSidebar],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminPageSidebar);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
