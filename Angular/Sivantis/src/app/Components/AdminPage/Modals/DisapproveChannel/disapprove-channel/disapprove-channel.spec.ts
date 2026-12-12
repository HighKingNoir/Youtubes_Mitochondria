import { ComponentFixture, TestBed } from '@angular/core/testing';

import { DisapproveChannel } from './disapprove-channel';

describe('DisapproveChannel', () => {
  let component: DisapproveChannel;
  let fixture: ComponentFixture<DisapproveChannel>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DisapproveChannel],
    }).compileComponents();

    fixture = TestBed.createComponent(DisapproveChannel);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
