import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AddStreamerRedirect } from './add-streamer-redirect';

describe('AddStreamerRedirect', () => {
  let component: AddStreamerRedirect;
  let fixture: ComponentFixture<AddStreamerRedirect>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AddStreamerRedirect],
    }).compileComponents();

    fixture = TestBed.createComponent(AddStreamerRedirect);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
