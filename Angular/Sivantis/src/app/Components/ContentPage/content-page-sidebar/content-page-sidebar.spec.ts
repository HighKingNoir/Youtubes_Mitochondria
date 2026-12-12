import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ContentPageSidebar } from './content-page-sidebar';

describe('ContentPageSidebar', () => {
  let component: ContentPageSidebar;
  let fixture: ComponentFixture<ContentPageSidebar>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ContentPageSidebar],
    }).compileComponents();

    fixture = TestBed.createComponent(ContentPageSidebar);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
