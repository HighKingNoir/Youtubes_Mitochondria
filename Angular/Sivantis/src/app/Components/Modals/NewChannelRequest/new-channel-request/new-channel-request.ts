import { Component, Input } from '@angular/core';
import { Router } from '@angular/router';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';

@Component({
  selector: 'app-new-channel-request',
  imports: [],
  templateUrl: './new-channel-request.html',
  styleUrl: './new-channel-request.css',
})
export class NewChannelRequest {
  @Input() channelName!: string
  
  constructor(
    public activeModal: NgbActiveModal,
    private router: Router, 
  ){

  }

  routeToChannel(){
    this.activeModal.close('Channel Page')
    this.router.navigateByUrl(`/Channel/${this.channelName}`)
  }
}
