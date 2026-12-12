import { HttpErrorResponse } from '@angular/common/http';
import { Component, Input } from '@angular/core';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../../Services/Authentication/authentication-service';
import { StreamerInfo, ChannelService } from '../../../../../Services/Channel/channel-service';
import { SelectPlatform } from '../../../../Modals/SelectPlatform/select-platform/select-platform';

@Component({
  selector: 'app-edit-streamer-info',
  imports: [],
  templateUrl: './edit-streamer-info.html',
  styleUrl: './edit-streamer-info.css',
})
export class EditStreamerInfo {

  @Input() streamerInfo: StreamerInfo[] = []
  @Input() channelName: string = ''


  constructor(
    public activeModal: NgbActiveModal,
    private alertService: AlertService,
    private modalService: NgbModal,
    private channelService: ChannelService,
  ){

  }

  addStreamerInfo() {
    localStorage.setItem("addStreamerInfoRedirect",this.channelName)
    this.modalService.open(SelectPlatform, {size: 'md', scrollable: true,centered: true , animation: false})
  }

  removeStreamerInfo(index: number) {
    if (this.streamerInfo.length == 1) {
      this.alertService.addAlert("You must have at least one Stream Info", "danger");
      return
    }
    if (index !== -1) {
      this.channelService.removeStreamerInfo(this.channelName, index).subscribe({
        next: () => {
          this.alertService.addAlert("Streamer Info removed", 'success')
          this.streamerInfo.splice(index, 1);
          this.activeModal.close("successful")
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {}
      });
    }
  }
  
}
