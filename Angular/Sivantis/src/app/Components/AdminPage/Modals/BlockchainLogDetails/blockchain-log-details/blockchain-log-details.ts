
import { Component, inject, Input } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { ContractLogs, TransactionLogService } from '../../../../../Services/TransactionLogs/transaction-log-service';
import { AdminService } from '../../../../../Services/Admin/admin-service';
import { NumberFormatPipe } from '../../../../Pipe/number-format.pipe';

@Component({
  selector: 'app-blockchain-log-details',
  imports: [NumberFormatPipe],
  templateUrl: './blockchain-log-details.html',
  styleUrl: './blockchain-log-details.css',
})
export class BlockchainLogDetails {

  public activeModal = inject(NgbActiveModal);
  private adminService = inject(AdminService);
  private alertService = inject(AlertService);

  @Input() log!: ContractLogs;

  resolveLog(){
    if(this.log.contractEnum === 'ClientMultiCall'){
      this.adminService.resolveMultiFunctionContactLog(this.log.logId).subscribe({
        next: (result) => {
          this.alertService.addAlert("Resolve Submitted", "success")
          this.activeModal.close("successful")
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {}
      }); 
    }
    if(this.log.contractEnum === 'ServerBatchCall'){
      this.adminService.resolveBatchFunctionContactLog(this.log.logId).subscribe({
        next: (result) => {
          this.alertService.addAlert("Resolve Submitted", "success")
          this.activeModal.close("successful")
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {}
      }); 
    }
    else{
      this.adminService.resolveSingleFunctionContactLog(this.log.logId).subscribe({
        next: (result) => {
          this.alertService.addAlert("Resolve Submitted", "success")
          this.activeModal.close("successful")
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {}
      }); 
    }
  }

  splitLog(){
    this.adminService.splitMultiCall(this.log.logId).subscribe({
      next: (result) => {
        this.alertService.addAlert("Resolve Submitted", "success")
        this.activeModal.close("successful")
      },
      error: (err) => {
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {}
    }); 
  }

  resolveOnChain(){
    this.adminService.resolveContactLogOnChain(this.log.logId).subscribe({
      next: (result) => {
        this.alertService.addAlert("Resolve Submitted", "success")
        this.activeModal.close("successful")
      },
      error: (err) => {
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {}
    }); 
  }

}
