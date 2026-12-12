import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SubmitToTourney } from './submit-to-tourney';

describe('SubmitToTourney', () => {
  let component: SubmitToTourney;
  let fixture: ComponentFixture<SubmitToTourney>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SubmitToTourney],
    }).compileComponents();

    fixture = TestBed.createComponent(SubmitToTourney);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
