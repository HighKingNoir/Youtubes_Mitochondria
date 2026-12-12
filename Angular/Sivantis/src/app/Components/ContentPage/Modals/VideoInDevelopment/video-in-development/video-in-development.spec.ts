import { ComponentFixture, TestBed } from '@angular/core/testing';

import { VideoInDevelopment } from './video-in-development';

describe('VideoInDevelopment', () => {
  let component: VideoInDevelopment;
  let fixture: ComponentFixture<VideoInDevelopment>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [VideoInDevelopment],
    }).compileComponents();

    fixture = TestBed.createComponent(VideoInDevelopment);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
