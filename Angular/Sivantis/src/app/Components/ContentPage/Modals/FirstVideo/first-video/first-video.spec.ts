import { ComponentFixture, TestBed } from '@angular/core/testing';

import { FirstVideo } from './first-video';

describe('FirstVideo', () => {
  let component: FirstVideo;
  let fixture: ComponentFixture<FirstVideo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FirstVideo],
    }).compileComponents();

    fixture = TestBed.createComponent(FirstVideo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
