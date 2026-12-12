import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';

export interface BatchResultData {
  successCount: number;
  failCount: number;
  failureBreakdown: Record<string, number>;
  detailedFailures: { contentId: string; reason: string }[];
}

@Component({
  selector: 'app-batch-result-modal',
  imports: [CommonModule],
  templateUrl: './batch-result-modal.html',
  styleUrl: './batch-result-modal.css',
})
export class BatchResultModal {
  @Input() data!: BatchResultData;

  constructor(public activeModal: NgbActiveModal,){}


  getFailureReasons(): string[] {
    return Object.keys(this.data.failureBreakdown);
  }
}
