import { ComponentFixture, TestBed } from '@angular/core/testing';

import { StreamerRedirect } from './streamer-redirect';

describe('StreamerRedirect', () => {
  let component: StreamerRedirect;
  let fixture: ComponentFixture<StreamerRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StreamerRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(StreamerRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
