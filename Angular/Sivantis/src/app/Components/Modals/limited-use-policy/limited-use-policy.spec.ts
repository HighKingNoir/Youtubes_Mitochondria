import { ComponentFixture, TestBed } from '@angular/core/testing';

import { LimitedUsePolicy } from './limited-use-policy';

describe('LimitedUsePolicy', () => {
  let component: LimitedUsePolicy;
  let fixture: ComponentFixture<LimitedUsePolicy>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LimitedUsePolicy],
    }).compileComponents();

    fixture = TestBed.createComponent(LimitedUsePolicy);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
