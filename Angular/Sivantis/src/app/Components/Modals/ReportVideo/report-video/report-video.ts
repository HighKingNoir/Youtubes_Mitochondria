import { Component, inject, Input, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, FormGroup, FormControl, Validators } from '@angular/forms';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { ContentService, ReportContentRequestPayload } from '../../../../Services/Content/content-service';
import { UserService } from '../../../../Services/User/user-service';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
  selector: 'app-report-video',
  imports: [ReactiveFormsModule],
  templateUrl: './report-video.html',
  styleUrl: './report-video.css',
})
export class ReportVideo {
  private userService = inject(UserService);
  private formBuilder = inject(FormBuilder);
  private authService = inject(AuthenticationService);
  private contentService = inject(ContentService);
  private alertService = inject(AlertService);
  public activeModal = inject(NgbActiveModal);

  reportVideoForm: FormGroup;
  currentReportLength = signal(0);

  User = toSignal(this.userService.userProfile$, { requireSync: true });


  @Input() contentID = '';

  constructor(){
    this.reportVideoForm = this.formBuilder.group({
      report: new FormControl('', [Validators.required]), // Remove square brackets
    });
  }


  submit(){
    const reportContentRequestPayload: ReportContentRequestPayload = {
      contentID: this.contentID,
      report: this.reportVideoForm.get('report')?.value
    }
    this.contentService.reportVideo(reportContentRequestPayload).subscribe({
      next: () => {
      },
      error: (error) => {
        this.alertService.addAlert(error, 'danger')
      },
      complete: () => {
        this.alertService.addAlert("Video Successfully Reported", 'success')
        this.activeModal.close('Content Successfully Reported')
      }
    })

  }

  updateReportCounter() {
    const maxLength = 300;
    const currentReportLength = (document.getElementById('reportText') as HTMLTextAreaElement).value.length;
    this.currentReportLength.set(Math.min(currentReportLength, maxLength));
  }

  resizeReportTextarea(): void {
    const textarea = document.querySelector('textarea');
    if(textarea){
      textarea.style.height = 'auto';  // Reset the height to auto
      textarea.style.height = textarea.scrollHeight + 'px';  // Set the height based on content
    }
  }

  onReportTextareaKeydown(event: KeyboardEvent) {
    if (event.key === 'Enter') {
      event.preventDefault(); // Prevent creating a new line
    }
  }
}
