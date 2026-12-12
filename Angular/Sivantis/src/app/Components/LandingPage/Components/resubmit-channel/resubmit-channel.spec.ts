import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ResubmitChannel } from './resubmit-channel';

describe('ResubmitChannel', () => {
  let component: ResubmitChannel;
  let fixture: ComponentFixture<ResubmitChannel>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ResubmitChannel],
    }).compileComponents();

    fixture = TestBed.createComponent(ResubmitChannel);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
