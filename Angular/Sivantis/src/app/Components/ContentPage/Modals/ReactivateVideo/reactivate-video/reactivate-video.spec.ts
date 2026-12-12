import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ReactivateVideo } from './reactivate-video';

describe('ReactivateVideo', () => {
  let component: ReactivateVideo;
  let fixture: ComponentFixture<ReactivateVideo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReactivateVideo],
    }).compileComponents();

    fixture = TestBed.createComponent(ReactivateVideo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
