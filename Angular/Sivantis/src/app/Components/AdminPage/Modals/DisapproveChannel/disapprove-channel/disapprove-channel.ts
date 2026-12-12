import { Component, Input } from '@angular/core';
import { ReactiveFormsModule, FormGroup, FormBuilder, FormControl, Validators } from '@angular/forms';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../../Services/Authentication/authentication-service';
import { ChannelService } from '../../../../../Services/Channel/channel-service';
import { AdminService, DisapproveChannelResponsePayload } from '../../../../../Services/Admin/admin-service';

@Component({
  selector: 'app-disapprove-channel',
  imports: [ReactiveFormsModule],
  templateUrl: './disapprove-channel.html',
  styleUrl: './disapprove-channel.css',
})
export class DisapproveChannel {

  currentDescriptionLength = 0;
  showDescriptionCounter = false;

  @Input() channelId!: string
  @Input() channelName!: string

  reasonForm: FormGroup;

  constructor(
    private activeModal: NgbActiveModal,
    private formBuilder: FormBuilder,
    private adminService:AdminService,
    private alertService: AlertService,
  ){

    this.reasonForm = this.formBuilder.group({
      reason: new FormControl('', [Validators.required]), // Remove square brackets
    });

  }

  submit(){
    const disapproveChannelResponsePayload: DisapproveChannelResponsePayload = {
      channelID: this.channelId,
      reason: this.reasonForm.get("reason")?.value
    }
    this.adminService.disapproveChannel(disapproveChannelResponsePayload).subscribe({
      next: () => {
        this.activeModal.close("success")
      },
      error: () => {
        this.alertService.addAlert("Unable to send Payload", "danger")
      },
      complete: () => {}
    })

  }
}
