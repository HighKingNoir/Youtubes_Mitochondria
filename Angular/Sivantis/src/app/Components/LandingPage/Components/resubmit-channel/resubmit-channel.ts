import { ChangeDetectorRef, Component, OnInit, signal } from '@angular/core';
import { ReactiveFormsModule, FormArray, FormGroup, FormBuilder, FormControl, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { ChannelService, StreamerInfo, Channel, ChannelRequestPayload, ResubmitChannelRequestPayload } from '../../../../Services/Channel/channel-service';
import { EditChannelService } from '../../../../Services/Channel/EditChannel/edit-channel-service';
import { SelectPlatform } from '../../../Modals/SelectPlatform/select-platform/select-platform';
import { Confirmation } from '../../../Modals/Confirmation/confirmation/confirmation';
import { finalize } from 'rxjs';

@Component({
  selector: 'app-resubmit-channel',
  imports: [ReactiveFormsModule],
  templateUrl: './resubmit-channel.html',
  styleUrl: './resubmit-channel.css',
})
export class ResubmitChannel implements OnInit{
  formControls: FormArray;
  enteredChannelLogo = signal('');
  ChannelRequestForm: FormGroup;
  
  constructor(
    private alertService:AlertService ,
    private channelService: ChannelService, 
    private fb: FormBuilder, 
    private modalService: NgbModal,
    private editChannelService:EditChannelService,
    private authServce: AuthenticationService,
    private route: ActivatedRoute,
    private cdr: ChangeDetectorRef
  ){
      this.formControls = this.fb.array([]);
      
      this.ChannelRequestForm = this.fb.group({
        formControls: this.formControls,
      });
    }
  
  ngOnInit(): void {
    const editChannelData = localStorage.getItem('editChannelData');
    if(editChannelData){
      this.setFormControls(this.editChannelService.getStreamerInfo())
    }
    else{
      this.channelService.getChannelByName(this.route.snapshot.params['name']).subscribe((channel: Channel) => {
        this.editChannelService.setChannel(channel)
        this.setFormControls(channel.streamerInfo)
        this.cdr.detectChanges();
      })
    }
  
  }

  setFormControls(streamerInfo: StreamerInfo[]){
    streamerInfo.forEach((streamerInfo) => {
      this.formControls.push(
        new FormGroup({
          streamerId: new FormControl(streamerInfo.streamerId),
          platform: new FormControl(streamerInfo.platform),
          username: new FormControl(streamerInfo.username),
          averageWeeklyViewers: new FormControl(0, [Validators.min(0)]),
        })
      );
    });
  }

    addFormControl() {
      this.modalService.open(SelectPlatform, {size: 'md', scrollable: true,centered: true , animation: false})
    }

    removeFormControl(index: number) {
      this.formControls.removeAt(index);
      this.editChannelService.removeStreamerInfo(index)
    }
  
  isResetting = false;

ResetChanges() {
  if (this.isResetting) return; 
  
  this.isResetting = true;
  
  this.channelService.getChannelByName(this.route.snapshot.params['name']).pipe(
    finalize(() => {
      this.isResetting = false; 
      this.cdr.detectChanges();
    })
  ).subscribe((channel: Channel) => {
      this.editChannelService.setChannel(channel);
      this.formControls.clear();
      this.setFormControls(channel.streamerInfo);
      this.cdr.detectChanges();
  });
}
  
    Submit(){
      const modalRef = this.modalService.open(Confirmation, {size: 'md', scrollable: true,centered: true , animation: false})
      modalRef.componentInstance.message = "If your channel(s) does not exceed the minimum required average weekly viewers of " + this.channelService.getMinAWV() + ", there's a likelihood your request will get denied. Do you wish to continue?"
      modalRef.result.then(result => {
        if(result === 'continue'){
          this.sendRequest()
        }
      })
    }
  
  
  sendRequest(){
    const channelRequestPayload: ResubmitChannelRequestPayload = {
      channelName: this.route.snapshot.params['name'],
      steamerInfo: this.formControls.value,
    }
    this.channelService.resubmitChannel(channelRequestPayload).subscribe({
      next: () => {
        this.alertService.addAlert("Resubmission  Successful", "success")
        this.editChannelService.clearLocalStorage()
      },
      error: (err) => {
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {}
    })
  } 

}
