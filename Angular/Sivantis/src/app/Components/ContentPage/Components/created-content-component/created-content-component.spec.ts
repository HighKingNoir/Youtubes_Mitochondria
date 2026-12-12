import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CreatedContentComponent } from './created-content-component';

describe('CreatedContentComponent', () => {
  let component: CreatedContentComponent;
  let fixture: ComponentFixture<CreatedContentComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreatedContentComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(CreatedContentComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
