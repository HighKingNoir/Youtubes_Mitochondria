import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EditStreamerInfo } from './edit-streamer-info';

describe('EditStreamerInfo', () => {
  let component: EditStreamerInfo;
  let fixture: ComponentFixture<EditStreamerInfo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EditStreamerInfo],
    }).compileComponents();

    fixture = TestBed.createComponent(EditStreamerInfo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
