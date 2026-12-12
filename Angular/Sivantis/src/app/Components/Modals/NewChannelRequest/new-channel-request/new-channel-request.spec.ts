import { ComponentFixture, TestBed } from '@angular/core/testing';

import { NewChannelRequest } from './new-channel-request';

describe('NewChannelRequest', () => {
  let component: NewChannelRequest;
  let fixture: ComponentFixture<NewChannelRequest>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NewChannelRequest],
    }).compileComponents();

    fixture = TestBed.createComponent(NewChannelRequest);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
