import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CompleteVideo } from './complete-video';

describe('CompleteVideo', () => {
  let component: CompleteVideo;
  let fixture: ComponentFixture<CompleteVideo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CompleteVideo],
    }).compileComponents();

    fixture = TestBed.createComponent(CompleteVideo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
