import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AdminChannelRequest } from './admin-channel-request';

describe('AdminChannelRequest', () => {
  let component: AdminChannelRequest;
  let fixture: ComponentFixture<AdminChannelRequest>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminChannelRequest],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminChannelRequest);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
