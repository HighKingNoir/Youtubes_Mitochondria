import { ComponentFixture, TestBed } from '@angular/core/testing';

import { BatchResultModal } from './batch-result-modal';

describe('BatchResultModal', () => {
  let component: BatchResultModal;
  let fixture: ComponentFixture<BatchResultModal>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BatchResultModal],
    }).compileComponents();

    fixture = TestBed.createComponent(BatchResultModal);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
