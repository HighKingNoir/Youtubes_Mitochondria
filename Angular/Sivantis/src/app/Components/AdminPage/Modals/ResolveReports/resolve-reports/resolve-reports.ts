import { Component, Input, OnInit } from '@angular/core';
import { Content, ContentReport, ContentService } from '../../../../../Services/Content/content-service';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { TimestampConverterPipe } from '../../../../Pipe/TimeStamp/timestamp-converter.pipe';
import { AdminService, ResolveReportRequestPayload } from '../../../../../Services/Admin/admin-service';

@Component({
  selector: 'app-resolve-reports',
  imports: [TimestampConverterPipe],
  templateUrl: './resolve-reports.html',
  styleUrl: './resolve-reports.css',
})
export class ResolveReports implements OnInit{
  @Input() content!: Content

  constructor(
    private adminService: AdminService,
    private alertService: AlertService,
    public activeModal: NgbActiveModal,
  ){

  }
  ngOnInit(): void {
    this.adminService.setReportedContent(this.content)
  }

  resolveAll(){
    const resolveReportRequestPayload: ResolveReportRequestPayload = {
      contentID: this.content.contentId,
      reporterIDs: []
    }
    this.adminService.resolveAllReports(resolveReportRequestPayload).subscribe({
      next: (newContent: any) => {
        this.content = newContent
        this.adminService.setReportedContent(this.content)
        this.alertService.addAlert("All Reports Resolved", "success")
        this.activeModal.close('Done')
      },
      error: (err) => {
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {
          
      },
    })
  }

  resolve(reporterID: string){
    const reporterIDs = new Array<string>
    reporterIDs.push(reporterID);
    const resolveReportRequestPayload: ResolveReportRequestPayload = {
      contentID: this.content.contentId,
      reporterIDs: reporterIDs
    }
      this.adminService.resolveReport(resolveReportRequestPayload).subscribe({
        next: (newContent: any) => {
          const index = this.content.contentReports.findIndex(report => report.reporterId === reporterID);
          if(index != -1){
            this.content.contentReports.splice(index, 1);
          }
          this.adminService.setReportedContent(newContent)
          this.alertService.addAlert("Report Resolved", "success")
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {
            
        },
      })
  }

  ignore(reporterID: string){
    const reporterIDs = new Array<string>
    reporterIDs.push(reporterID);
    const resolveReportRequestPayload: ResolveReportRequestPayload = {
      contentID: this.content.contentId,
      reporterIDs: reporterIDs
    }
    this.adminService.ignoreReport(resolveReportRequestPayload).subscribe({
      next: (newContent: any) => {
        const index = this.content.contentReports.findIndex(report => report.reporterId === reporterID);
        if(index != -1){
          this.content.contentReports.splice(index, 1);
        }
        this.adminService.setReportedContent(newContent)
        this.alertService.addAlert("Report Ignored", "success")
      },
      error: (err) => {
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {
          
      },
    })

  }

  ignoreAll(){
    const resolveReportRequestPayload: ResolveReportRequestPayload = {
      contentID: this.content.contentId,
      reporterIDs: []
    }
      this.adminService.ignoreAllReports(resolveReportRequestPayload).subscribe({
        next: (newContent: any) => {
          this.content = newContent
          this.adminService.setReportedContent(this.content)
          this.alertService.addAlert("All Reports Ignored", "success")
          this.activeModal.close('Done')
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {
            
        },
      })

  }


}
