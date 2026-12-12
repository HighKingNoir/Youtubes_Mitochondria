import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EditStreamerRedirect } from './edit-streamer-redirect';

describe('EditStreamerRedirect', () => {
  let component: EditStreamerRedirect;
  let fixture: ComponentFixture<EditStreamerRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EditStreamerRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(EditStreamerRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
