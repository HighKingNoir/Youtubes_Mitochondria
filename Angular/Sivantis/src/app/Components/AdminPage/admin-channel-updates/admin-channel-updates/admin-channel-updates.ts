import { Component, HostListener, OnInit, signal, WritableSignal } from '@angular/core';
import { AdminService, ChannelStreamerInfoRequestPayload } from '../../../../Services/Admin/admin-service';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { isNumber } from '../../../../Directives/Validators/isNumber';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { Channel, StreamerInfo } from '../../../../Services/Channel/channel-service';

@Component({
  selector: 'app-admin-channel-updates',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './admin-channel-updates.html',
  styleUrl: './admin-channel-updates.css',
})
export class AdminChannelUpdates implements OnInit{
  needsUpdates: WritableSignal<Channel[]> = signal([])
  private createdAt?: string;
  private lastVideo = false
  private isScrollHandlerActive = false;
  AWVForm: FormGroup 
  loading = signal(false)

  constructor(
    private adminService: AdminService,
    public alertService:AlertService,
  ){
    this.AWVForm = new FormGroup({
      averageWeeklyViewers : new FormControl('',[Validators.required, isNumber]),
    })
  }



  
  ngOnInit(): void {
    this.fetchChannels();
  }

  fetchChannels(): void {
    if (this.lastVideo || !this.isScrollHandlerActive && this.needsUpdates().length > 0) return;

    this.isScrollHandlerActive = false;
    this.adminService.getChannelNeedingUpdate(this.createdAt).subscribe({
      next: (data: Channel[]) => {
        this.needsUpdates.update(existing => [...existing, ...data]);

        if (data.length === 50) {
          this.createdAt = data[data.length - 1].createdAt;
        } else {
          this.lastVideo = true;
        }
        this.isScrollHandlerActive = true;

        setTimeout(() => this.checkAndLoadMoreIfNeeded(), 100);
      },
      error: () => {
        this.isScrollHandlerActive = true;
      },
    });
  }

  updateChannel(channelID: string, streamerInfo: StreamerInfo[]) {
    const updateChannel: ChannelStreamerInfoRequestPayload = {
      channelId: channelID,
      streamerInfo: streamerInfo,
    };

    this.loading.set(true);
    this.adminService.updateAverageWeeklyViewers(updateChannel).subscribe({
      next: () => {
        this.needsUpdates.update(currentChannels =>
          currentChannels.filter(channel => channel.channelId !== channelID)
        );
        this.loading.set(false);
        this.alertService.addAlert("Channel Successfully Updated", 'success');

        setTimeout(() => this.checkAndLoadMoreIfNeeded(), 100);
      },
      error: () => {
        this.loading.set(false);
        this.alertService.addAlert("Channel Update Failed", "danger");
      },
    });
  }

  updateAWV(streamerInfo: StreamerInfo[], index: number) {
    const streamer = streamerInfo.at(index);
    const averageWeeklyViewers: number = this.AWVForm.get('averageWeeklyViewers')?.value
    if (streamer) {
        streamer.averageWeeklyViewers = averageWeeklyViewers;
    }
  }

  @HostListener('window:scroll', ['$event'])
  onScroll(event: any) { 
    this.checkAndLoadMoreIfNeeded();
  }

  private checkAndLoadMoreIfNeeded(): void {
    if (!this.isScrollHandlerActive || this.lastVideo) return;

    const windowHeight = 'innerHeight' in window ? window.innerHeight : document.documentElement.offsetHeight;
    const body = document.body;
    const html = document.documentElement;
    const docHeight = Math.max(body.scrollHeight, body.offsetHeight, html.clientHeight, html.scrollHeight, html.offsetHeight);
    const windowBottom = window.scrollY + windowHeight;

    if (windowBottom >= docHeight - 200) {
      this.fetchChannels();
    }
  }

}
