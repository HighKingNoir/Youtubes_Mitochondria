import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AdminChannelUpdates } from './admin-channel-updates';

describe('AdminChannelUpdates', () => {
  let component: AdminChannelUpdates;
  let fixture: ComponentFixture<AdminChannelUpdates>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminChannelUpdates],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminChannelUpdates);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
