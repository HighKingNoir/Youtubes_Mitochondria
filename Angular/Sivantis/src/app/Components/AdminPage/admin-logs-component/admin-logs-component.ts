import { Component, HostListener, inject, model, OnInit, signal, WritableSignal } from '@angular/core';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { ContractLogs, TransactionLogService } from '../../../Services/TransactionLogs/transaction-log-service';
import { NgClass, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { NumberFormatPipe } from '../../Pipe/number-format.pipe';
import { BlockchainLogDetails } from '../Modals/BlockchainLogDetails/blockchain-log-details/blockchain-log-details';
import { AdminService } from '../../../Services/Admin/admin-service';

@Component({
  selector: 'app-admin-logs-component',
  imports: [NgClass, NumberFormatPipe],
  templateUrl: './admin-logs-component.html',
  styleUrl: './admin-logs-component.css',
})
export class AdminLogsComponent implements OnInit{
  private adminService = inject(AdminService);
  private modalService =  inject(NgbModal) 

  isAllLogs = model<boolean>(false);

  logs: WritableSignal<ContractLogs[]> = signal([]);
  lastCreationDate?: string;
  lastLog = false
  isLoading = false;

  ngOnInit(): void {
    this.loadLatestLogs();
  }

  selectLogType(isAll: boolean) {
    if (this.isAllLogs() === isAll) return; 

    this.lastCreationDate = undefined;
    this.lastLog = false;
    this.logs.set([]);
    this.isAllLogs.set(isAll);
    this.loadLatestLogs();
}
  
  formatEstDateTime(creationDate: string): string {
  const date = new Date(creationDate);

  // Formats into ET/EST accurately based on daylight saving time
  return date.toLocaleString('en-US', {
    timeZone: 'America/New_York',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: true, // Use 24-hour format (matching your original format)
  }) + ' ET';
}
  
  openContractFunctionDetails(log: ContractLogs){
        const modalRef = this.modalService.open(BlockchainLogDetails, { size: 'md', scrollable: true, centered: true , animation: false, })
        modalRef.componentInstance.log = log
        modalRef.result.then((result) => {
        if(result === "successful"){
          this.logs.update(currentlogs =>
            currentlogs.filter(l => l.logId !== log.logId)
          );
          this.onScroll();
        }
      })
    }

  loadLatestLogs() {
    if (this.isLoading || this.lastLog) return;
    this.isLoading = true;
    if(this.isAllLogs()){
      this.adminService.getLatestLogs(this.lastCreationDate).subscribe({
        next: (data:ContractLogs[]) => {
          this.logs.update(existingLogs => [...existingLogs, ...data]);
          if (data.length == 50) {
            this.lastCreationDate = data[data.length - 1].creationDate;
          }
          else{
            this.lastLog = true
          }
          this.isLoading = false;
        },
        error: (err) => {
          this.isLoading = false;
        }
      });
    }
    else {
      this.adminService.getFailedLogs(this.lastCreationDate).subscribe({
        next: (data:ContractLogs[]) => {
          this.logs.update(existingLogs => [...existingLogs, ...data]);
          if (data.length == 50) {
            this.lastCreationDate = data[data.length - 1].creationDate;
          }
          else{
            this.lastLog = true
          }
          this.isLoading = false;
        },
        error: (err) => {
          this.isLoading = false;
        }
      });
    }
    
    
  }

  getStatusClass(status:string): string{
    switch (status) {
      case 'Completed':
        return 'complete';
      default:
        return 'failed';
    }
  }

  @HostListener('window:scroll', [])
  onScroll() {
    if (this.isLoading || this.lastLog) return;

    const scrollPosition = window.innerHeight + window.scrollY;
    const threshold = document.documentElement.scrollHeight - 100;

    if (scrollPosition >= threshold) {
      this.loadLatestLogs();
    }
  }

}
