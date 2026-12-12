import { Component, inject, Input, OnDestroy, OnInit, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, FormGroup, FormControl, Validators, ValidatorFn, AbstractControl, ValidationErrors } from '@angular/forms';
import { NgbDatepickerModule, NgbActiveModal, NgbDateStruct } from '@ng-bootstrap/ng-bootstrap';
import { UploadVideoInfoService } from '../../../../Services/UploadVideoInfo/upload-video-info-service';
import { Content, ContentService } from '../../../../Services/Content/content-service';
import { toSignal } from '@angular/core/rxjs-interop';
import { PriceFeedService } from '../../../../Services/Blockchain/PriceFeed/price-feed-service';
import { ChannelService } from '../../../../Services/Channel/channel-service';
import { ChannelServiceContract } from '../../../../Services/Blockchain/SmartContracts/Channel/channel-service-contract';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { NumberFormatPipe } from '../../../Pipe/number-format.pipe';

@Component({
  selector: 'app-confirmation',
  imports: [ReactiveFormsModule, NgbDatepickerModule, NumberFormatPipe],
  templateUrl: './confirmation.html',
  styleUrl: './confirmation.css',
})
export class Confirmation implements OnInit, OnDestroy{
  public activeModal = inject(NgbActiveModal);
  private formBuilder = inject(FormBuilder);
  private videoInfo = inject(UploadVideoInfoService)
  private priceFeed = inject(PriceFeedService);
  private channelService = inject(ChannelService)
  private channelServiceContract = inject(ChannelServiceContract) 
  private alertService = inject(AlertService)
  private contentService = inject(ContentService);  

  releaseDateMin: NgbDateStruct;
  @Input() message = '';
  @Input() videoConfirmation?: VideoConfirmation;
  @Input() reactivateContent = false;
  @Input() youtubeVideoInfo?: any
  @Input() nonAuctionItems?: Content[]

  MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  userChannel = toSignal(this.channelService.userChannels$, { requireSync: true });
  userChannelAWV = this.channelService.userChannelAWV;
  channelBalance = signal(0);
  totalCost = signal(0)
  releaseDateForm: FormGroup
  constructor(

  ){
    const twoDaysFromToday = new Date();
    twoDaysFromToday.setDate(twoDaysFromToday.getDate() + 2); // 2 days ahead

    this.releaseDateMin = {
      year: twoDaysFromToday.getFullYear(),
      month: twoDaysFromToday.getMonth() + 1,
      day: twoDaysFromToday.getDate()
    };

    this.releaseDateForm = this.formBuilder.group({
      ReleaseDate: new FormControl('', [Validators.required, this.minDateValidator(twoDaysFromToday)]), // Remove square brackets
    });
  }

  ngOnInit(): void {
    if(this.nonAuctionItems){
      this.priceFeed.connect();
      this.channelServiceContract.callGetChannelBalance(this.userChannel()[0].channelId).then(balance => {
        if(balance == 0) return
        this.channelService.getChannelPendingManaAmount(this.userChannel()[0].channelId).subscribe(manaAmount => {
          this.channelBalance.set(balance - manaAmount)
        })
      })

      let totalCost = 0;
      for (const content of this.nonAuctionItems) {
        totalCost = totalCost + this.getCost(content.contentType)
      }
      this.totalCost.set(totalCost / 4)
    }
    
  }


  ngOnDestroy(): void {
    if(this.nonAuctionItems){
      this.priceFeed.disconnect();
    }
    
  }

  getCost(type: string): number {
    switch (type) {
      case 'Short Film':
        return (this.contentService.shortFilmPrice * this.userChannelAWV());
      case 'Sport':
        return (this.contentService.sportsPrice * this.userChannelAWV());
      case 'Concert':
        return (this.contentService.concertPrice * this.userChannelAWV());
      case 'Movie':
        return (this.contentService.moviePrice * this.userChannelAWV());
      default:
        return 0;
    }
  }


   markDisabled = (date: NgbDateStruct) => {
    const today = new Date();
    today.setDate(today.getDate() + 2); // 2 days ahead
  
    const current = new Date(date.year, date.month - 1, date.day);
    return current < today;
  };
   

  continue(){
    if(this.reactivateContent){
      this.videoInfo.setNewReleaseDate(this.releaseDateForm.get('ReleaseDate')?.value)
    }
    if(this.nonAuctionItems){
      if(this.totalCost() > (this.channelBalance() * (this.MANA_PRICE() ?? 0))){
        this.alertService.addAlert("Insufficient funds", "danger")
        return
      }
    }
    this.activeModal.close('continue')
  }

  minDateValidator(minDate: Date): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const selectedDate = control.value;
  
      if (selectedDate < minDate) {
        return { minDate: true }; // Validation failed
      }
      return null; // Validation passed
    };
  }

  lessThan10Minutes(duration: string):boolean{
    const regex = /PT(\d+H)?(\d+M)?(\d+S)?/;
    const matches = duration.match(regex);

    if (!matches) {
      return true; // Invalid duration format
    }

    let hours = 0;
    let minutes = 0;
    let seconds = 0;

    if (matches[1]) {
      hours = parseInt(matches[1].replace('H', ''), 10);
    }

    if (matches[2]) {
      minutes = parseInt(matches[2].replace('M', ''), 10);
    }

    if (matches[3]) {
      seconds = parseInt(matches[3].replace('S', ''), 10);
    }

    return (hours * 60 + minutes + seconds / 60) < 10; 
  }
  }

export interface VideoConfirmation{
    contentName: string;
    description: string;
    thumbnail: string;
}
