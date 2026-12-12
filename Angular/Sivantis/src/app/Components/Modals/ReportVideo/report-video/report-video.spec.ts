import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ReportVideo } from './report-video';

describe('ReportVideo', () => {
  let component: ReportVideo;
  let fixture: ComponentFixture<ReportVideo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReportVideo],
    }).compileComponents();

    fixture = TestBed.createComponent(ReportVideo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
