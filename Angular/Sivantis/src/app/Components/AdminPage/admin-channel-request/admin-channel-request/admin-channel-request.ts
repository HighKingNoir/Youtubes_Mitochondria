import { Component, HostListener, OnInit, signal, WritableSignal } from '@angular/core';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { Channel, ChannelService, StreamerInfo } from '../../../../Services/Channel/channel-service';
import { isNumber } from '../../../../Directives/Validators/isNumber';
import { AdminService, ChannelStreamerInfoRequestPayload } from '../../../../Services/Admin/admin-service';
import { DisapproveChannel } from '../../Modals/DisapproveChannel/disapprove-channel/disapprove-channel';

@Component({
  selector: 'app-admin-channel-request',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './admin-channel-request.html',
  styleUrl: './admin-channel-request.css',
})
export class AdminChannelRequest implements OnInit{
  ChannelRequest: WritableSignal<Channel[]> = signal([])
  AWVForm: FormGroup 
  loading = signal(false)
  private lastVideo = false
  private resubmissionDate?: string;
  private isScrollHandlerActive = false;
  
  constructor(
    private modalService: NgbModal,
    private alertService: AlertService,
    private adminService: AdminService
  ){
    this.AWVForm = new FormGroup({
      averageWeeklyViewers : new FormControl('',[Validators.required, isNumber]),
    })
  }

  
  ngOnInit(): void {
    this.adminService.getChannelRequest(this.resubmissionDate).subscribe({
      next: (data:any) => {
        this.ChannelRequest.set(data);
        if (data.length == 50) {
          this.resubmissionDate = data[data.length - 1].nextAvailableResubmitDate;
        }
        else{
          this.lastVideo = true
        }
        this.isScrollHandlerActive = true
      },
      error: () => {
        this.isScrollHandlerActive = true
      },
      complete: () => {}
    });
  }

  approveChannel(channelID: string, streamerInfo: StreamerInfo[]){
    const approveChannel: ChannelStreamerInfoRequestPayload = {
      channelId: channelID,
      streamerInfo: streamerInfo
    }
    this.loading.set(true)
    this.adminService.approveChannel(approveChannel).subscribe(() => {
      this.ChannelRequest.update(currentChannels => 
        currentChannels.filter(channel => channel.channelId !== channelID)
      );
      this.alertService.addAlert("Channel Approved", "success")
      this.loading.set(false)
      this.onScroll();
    });
  }

  disapproveChannel(channelID: string, channelName: string,){
    const modalRef = this.modalService.open(DisapproveChannel, {size: 'md', scrollable: true,centered: true , animation: false})
    modalRef.componentInstance.channelId = channelID
    modalRef.componentInstance.channelName = channelName
    modalRef.result.then((result) => {
      if(result === "success"){
        this.ChannelRequest.update(currentChannels => 
          currentChannels.filter(channel => channel.channelId !== channelID)
        );
        this.alertService.addAlert("Channel Disapproved", "success")
        this.onScroll();
      }
    })
  }

  updateAWV(streamerInfo: StreamerInfo[], index: number) {
    const streamer = streamerInfo.at(index);
    const averageWeeklyViewers: number = this.AWVForm.get('averageWeeklyViewers')?.value
    if (streamer) {
        streamer.averageWeeklyViewers = averageWeeklyViewers;
    }
  }


  @HostListener('window:scroll', [])
  onScroll() {
    if(this.isScrollHandlerActive){
    const scrollPosition = window.innerHeight + window.scrollY;
    const threshold = document.documentElement.scrollHeight - 200;

    if (scrollPosition >= threshold) {  
        this.isScrollHandlerActive = false;
        if(this.lastVideo == false){
          this.adminService.getChannelRequest(this.resubmissionDate).subscribe({
            next: (data:Channel[]) => {
              this.ChannelRequest.update(existingChannels => [...existingChannels, ...data]);
              if (data.length == 50) {
                this.resubmissionDate = data[data.length - 1].nextAvailableResubmitDate;
              }
              else{
                this.lastVideo = true
              }
              this.isScrollHandlerActive = true;
            },
            error: () => {
              this.isScrollHandlerActive = true;
            },
            complete: () => {}
          });
        }
      }
    }
  }
}


