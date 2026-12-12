import { Component, inject, OnInit, signal, WritableSignal } from '@angular/core';
import { GoogleAPIService, UserInfo } from '../../../../../Services/GoogleApi/google-apiservice';

import { FormBuilder, FormGroup, FormControl, Validators, ValidatorFn, AbstractControl, ValidationErrors, ReactiveFormsModule } from '@angular/forms';
import { NgbActiveModal, NgbModal, NgbDateStruct, NgbDatepickerModule, NgbTooltipModule } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../../Services/Authentication/authentication-service';
import { ContentService, ContentRequestPayload, Content } from '../../../../../Services/Content/content-service';
import { UploadVideoInfoService } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';
import { UserService } from '../../../../../Services/User/user-service';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../../Services/YoutubeAPI/youtube-apiservice';
import { TrailerVideo } from '../../TrailerVideo/trailer-video/trailer-video';
import { toSignal } from '@angular/core/rxjs-interop';
import { FirstVideo } from '../../FirstVideo/first-video/first-video';

@Component({
  selector: 'app-complete-video',
  imports: [ReactiveFormsModule, NgbDatepickerModule, NgbTooltipModule],
  templateUrl: './complete-video.html',
  styleUrl: './complete-video.css',
})
export class CompleteVideo implements OnInit{
  public activeModal = inject(NgbActiveModal);
  private modalService = inject(NgbModal);
  private userService = inject(UserService);
  private contentService = inject(ContentService);
  private videoInfo = inject(UploadVideoInfoService);
  private googleAPIService = inject(GoogleAPIService);
  private youtubeAPI = inject(YoutubeAPIService);
  private formBuilder = inject(FormBuilder);
  public alertService = inject(AlertService);

  User = toSignal(this.userService.userProfile$, { requireSync: true });

  GoogleUser!: UserInfo
  youtubeVideoInfo: any
  maxBuyers: number;
  currentTitleLength = signal(0);
  trailerID: WritableSignal<string | undefined> = signal(undefined);
  showTitleCounter = signal(false);
  currentDescriptionLength = signal(0);
  showDescriptionCounter = signal(false);
  trailerMessage: WritableSignal<string | undefined> = signal(undefined)
  showStageOne = signal(true)
  loading: WritableSignal<string | undefined> = signal(undefined)
  releaseDateMin: NgbDateStruct;
  
  StageOneForm: FormGroup;
  StageTwoForm: FormGroup;

  constructor(){
    this.googleAPIService.userProfileSubject.subscribe(user => {
      if(user){
        this.GoogleUser = user;
      }
    }) 


    this.maxBuyers = this.contentService.maxNumberOfBuyers
    this.StageOneForm = this.formBuilder.group({
      VideoType: new FormControl('', [Validators.required]), // Remove square brackets
      VideoTitle: new FormControl('', [Validators.required]), // Remove square brackets
      NumBidders: new FormControl('', [Validators.required]), // Remove square brackets
      StartingCost: new FormControl('', [Validators.required]), // Remove square brackets
    });
    const twoDaysFromToday = new Date();
    twoDaysFromToday.setDate(twoDaysFromToday.getDate() + 2); // 2 days ahead

    this.releaseDateMin = {
      year: twoDaysFromToday.getFullYear(),
      month: twoDaysFromToday.getMonth() + 1,
      day: twoDaysFromToday.getDate()
    };

    this.StageTwoForm = this.formBuilder.group({
      ReleaseDate: new FormControl('', [Validators.required, this.minDateValidator(twoDaysFromToday)]), // Remove square brackets
      Description: new FormControl('', [Validators.required]), // Remove square brackets
    });

  }

  markDisabled = (date: NgbDateStruct) => {
    const today = new Date();
    today.setDate(today.getDate() + 2); // 2 days ahead
  
    const current = new Date(date.year, date.month - 1, date.day);
    return current < today;
  };
   
  
  ngOnInit(): void {
    this.youtubeVideoInfo = this.videoInfo.getSelectedMainYoutubeVideoInfo()
    this.StageOneForm.get("VideoTitle")?.setValue(this.youtubeVideoInfo.items[0].snippet.title)
    this.StageTwoForm.get("Description")?.setValue(this.youtubeVideoInfo.items[0].snippet.description)
  }

  greaterThanOrEqualOneHourFifteenMinutes(): boolean {
    const regex = /PT(\d+H)?(\d+M)?(\d+S)?/;
    const duration: string = this.youtubeVideoInfo.items[0].contentDetails.duration
    const matches = duration.match(regex);
  
    if (!matches) {
      return false; // Invalid duration format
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
  
    const totalMinutes = hours * 60 + minutes + seconds / 60;
  
    return totalMinutes >= 75; // Check if greater than or equal to 75 minutes (1 hour and 15 minutes)
  }

  isLive(): boolean{
    return this.youtubeVideoInfo.items[0].snippet.liveBroadcastContent === "upcoming"
  }

  onLinkTrailer(){
    if(!this.GoogleUser){
      this.alertService.addAlert("Error loading google user. Refreash Page", 'danger')
    }
    this.videoInfo.youtubeTrailerVideoInfo = undefined
    this.youtubeAPI.fetchLatestYouTubeVideos().subscribe((fetchedVideos: YoutubeVideoResponse) => {
      this.videoInfo.setYoutubeAllVideoInfo(fetchedVideos.items)
      const modalRef = this.modalService.open(TrailerVideo, { size: 'lg', scrollable: true, keyboard: false, animation: false, backdrop: 'static' })
      modalRef.componentInstance.nextPageToken = fetchedVideos.nextPageToken
      modalRef.result.then(() =>{
        this.trailerID.set(this.videoInfo.getSelectedTrailerYoutubeVideoInfo().videoId)
        if(this.trailerID()){
          this.youtubeAPI.fetchYoutTubeVideoByID(this.trailerID()!).subscribe(video =>{
            if(video.items[0].status.privacyStatus === "private"){
              this.trailerMessage.set("Your trailer is set to private. Consider setting your trailer to 'public' to allow everyone to view it.")
            }
            else{
              this.trailerMessage.set(undefined)
            }
          })
        }
      });
    });
  }

  removeTrailer(){
    this.trailerID.set(undefined)
    this.trailerMessage.set(undefined)
  }

  isStageOneFormValid(): boolean {
    if(this.StageOneForm.get("VideoType")?.value){
      if(this.isAuction(this.StageOneForm.get("VideoType")?.value)){
        return this.StageOneForm.valid;
      }
      else{
        if(this.StageOneForm.get("VideoType")?.value && this.StageOneForm.get("VideoTitle")?.value){
          return this.StageOneForm.get("VideoType")!.valid && this.StageOneForm.get("VideoTitle")!.valid
        }
      }
    } 
    return false
  }

  /*
  Opens stage two of posting new content
    On success, the user and the video information they provided is sent to CreateVideo popup2
    On failure, N/A
  */
  next(){
    if(this.trailerID()){
      this.showStageOne.set(false);
    }
    else{
      this.trailerMessage.set("Trailer is Required for all videos. Select a Trailer to proceed.")
    }
  }

  

  /*
  Creates a new video
    On success, Creates a new content entity with content type set to Active
    On failure, N/A
  */
  submit(){
    if(!this.GoogleUser){
      this.alertService.addAlert("Error loading google user. Refreash Page", 'danger')
    }
    const contentRequestPayload: ContentRequestPayload =  { 
      contentName: this.StageOneForm.get("VideoTitle")?.value,
      contentType: this.StageOneForm.get("VideoType")?.value,
      youtubeMainVideoID: this.youtubeVideoInfo.items[0].id,
      youtubeTrailerVideoID: this.trailerID()!,
      numbBidders: 0,
      description: this.StageTwoForm.get("Description")?.value,
      startingCost: 0,
      releaseDate: this.StageTwoForm.get("ReleaseDate")?.value,      
      privacyStatus: this.youtubeVideoInfo.items[0].status.privacyStatus,
      thumbnail: this.youtubeVideoInfo.items[0].snippet.thumbnails.high.url,
      duration: this.youtubeVideoInfo.items[0].contentDetails.duration,
      youtubeProfilePicture: this.GoogleUser.info.picture,
      youtubeUsername: this.GoogleUser.info.name,
      googleSubject: this.GoogleUser.info.sub,
      liveBroadcastContent: this.youtubeVideoInfo.items[0].snippet.liveBroadcastContent,
    }
    if(this.isAuction(this.StageOneForm.get("VideoType")?.value)){
      contentRequestPayload.numbBidders = this.StageOneForm.get("NumBidders")?.value;
      contentRequestPayload.startingCost = this.StageOneForm.get("StartingCost")?.value;
    }
    this.loading.set("Loading...")
    this.contentService.createCompleteContent(contentRequestPayload).subscribe({
      next: (data: Content) => {
        this.contentService.addCreatedContent(data)
        this.alertService.addAlert("Content Created", 'success')
        this.activeModal.close('Content Successfully Created')
        if(this.User().videosPosted == 0){
          this.userService.incrementVideosPosted()
          const modalRef = this.modalService.open(FirstVideo, {size: 'lg', scrollable: true,centered: true, keyboard: false, backdrop: 'static', animation: false})
          modalRef.componentInstance.releaseDate = data.releaseDate
        }

      },
      error: (error) => {
        this.alertService.addAlert(error, 'danger')
        this.loading.set(undefined)
      },
      complete: () => {
      }
      })

    
  }

  
  isAuction(videoType:string): boolean{
    return videoType == "Invention" || videoType == "Innovation"
  }

  

  updateTitleCounter() {
    this.showTitleCounter.set(true);
    const maxLength = 100;
    const currentTitleLength = (document.getElementById('videotitle') as HTMLTextAreaElement).value.length;
    this.currentTitleLength.set(Math.min(currentTitleLength, maxLength));
  }

  resizeTitleTextarea(): void {
    const textarea = document.querySelector('textarea');
    if(textarea){
      textarea.style.height = 'auto';  // Reset the height to auto
      textarea.style.height = textarea.scrollHeight + 'px';  // Set the height based on content
    }
  }

  onTitleTextareaKeydown(event: KeyboardEvent) {
    if (event.key === 'Enter') {
      event.preventDefault(); // Prevent creating a new line
    }
  }

  updateDescriptionCounter() {
    this.showDescriptionCounter.set(true);
    const maxLength = 5000;
    const currentDescriptionLength = (document.getElementById('videoDescription') as HTMLTextAreaElement).value.length;
    this.currentDescriptionLength.set(Math.min(currentDescriptionLength, maxLength));
  }

  resizeDescriptionTextarea(): void {
    const textarea = document.querySelector('textarea');
    if(textarea){
      textarea.style.height = 'auto';  // Reset the height to auto
      textarea.style.height = textarea.scrollHeight + 'px';  // Set the height based on content
    }
  }

  onDescriptionTextareaKeydown(event: KeyboardEvent) {
    if (event.key === 'Enter') {
      event.preventDefault(); // Prevent creating a new line
    }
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
}
