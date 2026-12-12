import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ChannelNameChanged } from './channel-name-changed';

describe('ChannelNameChanged', () => {
  let component: ChannelNameChanged;
  let fixture: ComponentFixture<ChannelNameChanged>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ChannelNameChanged],
    }).compileComponents();

    fixture = TestBed.createComponent(ChannelNameChanged);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
