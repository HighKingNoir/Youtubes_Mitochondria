import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ChangeChannelName } from './change-channel-name';

describe('ChangeChannelName', () => {
  let component: ChangeChannelName;
  let fixture: ComponentFixture<ChangeChannelName>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ChangeChannelName],
    }).compileComponents();

    fixture = TestBed.createComponent(ChangeChannelName);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
