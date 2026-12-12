import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ImportYoutubeVideo } from './import-youtube-video';

describe('ImportYoutubeVideo', () => {
  let component: ImportYoutubeVideo;
  let fixture: ComponentFixture<ImportYoutubeVideo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ImportYoutubeVideo],
    }).compileComponents();

    fixture = TestBed.createComponent(ImportYoutubeVideo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
