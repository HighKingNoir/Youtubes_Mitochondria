import { Component, ElementRef, OnInit, signal, ViewChild, WritableSignal } from '@angular/core';
import { ReactiveFormsModule, FormGroup, FormArray, FormBuilder, FormControl, Validators } from '@angular/forms';
import { NgbTooltipModule, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { ChannelService, ChannelRequestPayload, Channel } from '../../../../Services/Channel/channel-service';
import { CreateChannelService } from '../../../../Services/Channel/CreateChannel/create-channel-service';
import { NewChannelRequest } from '../../../Modals/NewChannelRequest/new-channel-request/new-channel-request';
import { SelectPlatform } from '../../../Modals/SelectPlatform/select-platform/select-platform';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { Confirmation } from '../../../Modals/Confirmation/confirmation/confirmation';

@Component({
  selector: 'app-create-channel',
  imports: [ReactiveFormsModule, NgbTooltipModule],
  templateUrl: './create-channel.html',
  styleUrl: './create-channel.css',
})
export class CreateChannel implements OnInit {
logoSelectionString = signal("Select Logo")
enteredChannelLogo: WritableSignal<string | undefined> = signal(undefined);
loading = signal(false)
ChannelRequestForm: FormGroup;
formControls: FormArray;
channelLogoError = signal(false)

@ViewChild('channelNameInput', { static: false }) channelNameInput!: ElementRef;


constructor(
  private alertService: AlertService,
  private channelService: ChannelService, 
  private fb: FormBuilder, 
  private modalService: NgbModal,
  private createChannelService:CreateChannelService,
  private authServce: AuthenticationService,
){
    const channelLogo = this.createChannelService.getChannelLogo()
    if(channelLogo){
      this.enteredChannelLogo.set(channelLogo);
      this.logoSelectionString.set("Change Logo")
    }
    this.formControls = this.fb.array([]);


    // Loop through each item in the streamerInfo array and create a FormControl for averageWeeklyViewers
    this.ChannelRequestForm = this.fb.group({
      formControls: this.formControls,
      channelName: new FormControl(this.createChannelService.getChannelName(),[Validators.required, Validators.pattern('^[a-zA-Z0-9_-]{3,20}$')], [this.channelService.validateChannelNameAvailability()]),
    });
  }
  ngOnInit(): void {
    this.createChannelService.getStreamerInfo().forEach((streamerInfo) => {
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



  updateLocalStorage(index: number) {
    // Update the specific control's value in the form controls array
    const updatedValue = this.formControls.at(index).get('averageWeeklyViewers')?.value;
    // Update the streamerInfo array in your createChannelService
    const streamerInfo = this.createChannelService.getStreamerInfo();
    streamerInfo[index].averageWeeklyViewers = updatedValue;
    this.createChannelService.setStreamerInfo(streamerInfo);
  }

  

  handleInputBlur() {
    const channelName = this.channelNameInput.nativeElement.value;
    this.createChannelService.setChannelName(channelName);
  }

  addFormControl() {
    this.modalService.open(SelectPlatform, {size: 'md', scrollable: true,centered: true , animation: false})
  }

  onLogoChange(event: any): void {
    const selectedFile = event.target.files[0];
    if (selectedFile) {
      // Check if the selected file is less than 4MB
      if (selectedFile.size <= 4096 * 1024) {
        // Handle the selected logo file (e.g., upload to server)
        this.logoSelectionString.set("Change Logo");
        const reader = new FileReader();
        reader.readAsDataURL(selectedFile);
        reader.onload = (event: any) => {
          this.enteredChannelLogo.set(event.target.result);
          if(this.enteredChannelLogo()){
            this.createChannelService.setChannelLogo(this.enteredChannelLogo());
            this.channelLogoError.set(false);
          }
        }
      } else {
        // File is too large, display an error message or take appropriate action
        this.alertService.addAlert("Selected file is larger than 4MB", "danger")
      }
    }
  }

  removeFormControl(index: number) {
    this.formControls.removeAt(index);
    this.createChannelService.removeStreamerInfo(index)
  }

  getUserTimezoneAbbreviation(): string {
    const userTimezone = Intl.DateTimeFormat().resolvedOptions().timeZone;
    return userTimezone || 'EST';
  }


  Submit(){
    if(this.enteredChannelLogo()){
      const modalRef = this.modalService.open(Confirmation, {size: 'md', scrollable: true,centered: true , animation: false})
      modalRef.componentInstance.message = "If your channel(s) do not exceed the minimum required average weekly viewers of " + this.channelService.getMinAWV() + ", there's a likelihood your request will get denied. Do you wish to continue?"
      modalRef.result.then(result => {
        if(result === 'continue'){
          this.sendRequest()
        }
      })
    }
    else{
      this.channelLogoError.set(true);
    }
  }


  sendRequest(){
    if(this.enteredChannelLogo()){
      const channelRequestPayload: ChannelRequestPayload = {
        channelLogo: this.enteredChannelLogo()!,
        channelName: this.ChannelRequestForm.get('channelName')?.value,
        steamerInfo: this.formControls.value,
      }
      this.loading.set(true)
      this.channelService.newChannel(channelRequestPayload).subscribe({
        next: (channel: Channel) => {
          this.logoSelectionString.set("Select Logo")
            this.enteredChannelLogo.set(undefined)
          this.ChannelRequestForm.reset()
          this.formControls = this.fb.array([]);
          this.channelService.setChannel(channel)
          this.createChannelService.clearLocalStorage()
          const modalRef = this.modalService.open(NewChannelRequest, {size: 'md', scrollable: true,centered: true , animation: false})
          modalRef.componentInstance.channelName = channelRequestPayload.channelName
          this.loading.set(false)
        },
        error: (error) => {
          this.alertService.addAlert(error, "danger")
          this.loading.set(false)
        },
        complete: () => {}
      })
    } else {
      this.channelLogoError.set(true);
    }
  }
  
}