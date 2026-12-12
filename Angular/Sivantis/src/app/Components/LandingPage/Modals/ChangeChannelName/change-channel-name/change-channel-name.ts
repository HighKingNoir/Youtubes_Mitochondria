import { Component, Input, OnInit, signal } from '@angular/core';
import { FormGroup, FormBuilder, FormControl, Validators, ReactiveFormsModule } from '@angular/forms';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { Channel, ChannelService } from '../../../../../Services/Channel/channel-service';
import { Confirmation } from '../../../../Modals/Confirmation/confirmation/confirmation';
import { GetMoreMana } from '../../../../Modals/get-more-mana/get-more-mana';
import { ChannelNameChanged } from '../../ChannelNameChanged/channel-name-changed/channel-name-changed';

@Component({
  selector: 'app-change-channel-name',
  imports: [ReactiveFormsModule],
  templateUrl: './change-channel-name.html',
  styleUrl: './change-channel-name.css',
})
export class ChangeChannelName implements OnInit{

  ChannelRequestForm!: FormGroup;
  @Input() channel!: Channel

  nextWalletChange = signal<string | undefined>(undefined);

  constructor(  
    public alertService:AlertService ,
    private channelService: ChannelService, 
    private fb: FormBuilder, 
    private modalService: NgbModal,
    public activeModal: NgbActiveModal,
  ){
  

    
  }

  ngOnInit() {
    // this.channel is now fully populated here!
    this.ChannelRequestForm = this.fb.group({
      channelName: new FormControl(
        this.channel?.channelName, 
        [Validators.required, Validators.pattern('^[a-zA-Z0-9_-]{3,20}$')], 
        [this.channelService.validateChannelNameAvailability()]
      ),
    });

      const nextTimeStr = this.channel.nextAvailableChangeChannelNameDate
      if (!nextTimeStr) return undefined;
  
      const nextTime = new Date(nextTimeStr).getTime();
      const now = Date.now();
  
      if (nextTime > now) {
        const formattedDate = new Date(nextTimeStr).toLocaleString();
        this.nextWalletChange.set(`Next change available: ${formattedDate}`)
      }

  }

  Submit(){
    const modalRef = this.modalService.open(Confirmation, {size: 'md', scrollable: true,centered: true , animation: false})
    modalRef.componentInstance.message = "Are you sure you want to change your channel name to " + this.ChannelRequestForm.get('channelName')?.value + "?"
    modalRef.result.then(result => {
      if(result === 'continue'){
        this.channelService.changeChannelName(this.channel.channelId, this.ChannelRequestForm.get('channelName')?.value).subscribe({
          next: () => {
            this.activeModal.close("complete")
            this.alertService.addAlert("Name Change Successful", 'success')
          },
          error: (err) => {
            this.activeModal.close("fail")
            this.alertService.addAlert(err, 'danger')
          }
        });
      }
    })
  }
}
