import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal, WritableSignal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, FormGroup, FormControl, Validators, ValidatorFn, AbstractControl, ValidationErrors } from '@angular/forms';
import { NgbDatepickerModule, NgbActiveModal, NgbDateStruct, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../../Services/Authentication/authentication-service';
import { ContentRequestPayload, ContentService } from '../../../../../Services/Content/content-service';
import { GoogleAPIService, UserInfo } from '../../../../../Services/GoogleApi/google-apiservice';
import { UploadVideoInfoService } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../../Services/YoutubeAPI/youtube-apiservice';
import { TrailerVideo } from '../../TrailerVideo/trailer-video/trailer-video';

@Component({
  selector: 'app-video-in-development',
  imports: [ReactiveFormsModule, NgbDatepickerModule],
  templateUrl: './video-in-development.html',
  styleUrl: './video-in-development.css',
})
export class VideoInDevelopment implements OnInit{
    public activeModal = inject(NgbActiveModal);
    private modalService = inject(NgbModal);
    private contentService = inject(ContentService); 
    private videoInfo = inject(UploadVideoInfoService);
    private googleAPIService = inject(GoogleAPIService);
    private youtubeAPI = inject(YoutubeAPIService);
    private formBuilder = inject(FormBuilder);
    private authServce = inject(AuthenticationService);
    public alertService = inject(AlertService);

  GoogleUser!: UserInfo
  youtubeTrailerVideoInfo!: any
  maxBuyers: number;
  currentTitleLength = signal(0);
  trailerID: WritableSignal<string | undefined> = signal(undefined);
  showTitleCounter = signal(false);
  currentDescriptionLength = signal(0);
  showDescriptionCounter = signal(false);
  trailerMessage: WritableSignal<string | undefined> = signal(undefined);
  showStageOne = signal(true)
  loading: WritableSignal<string | undefined> = signal(undefined);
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
              this.youtubeTrailerVideoInfo = video.items[0];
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
      youtubeMainVideoID: '',
      youtubeTrailerVideoID: this.youtubeTrailerVideoInfo.id,
      numbBidders: 0,
      description: this.StageTwoForm.get("Description")?.value,
      startingCost: 0,
      releaseDate: this.StageTwoForm.get("ReleaseDate")?.value,      
      privacyStatus: null,
      thumbnail: this.youtubeTrailerVideoInfo.snippet.thumbnails.high.url,
      duration: null,
      youtubeProfilePicture: this.GoogleUser.info.picture,
      youtubeUsername: this.GoogleUser.info.name,
      googleSubject: this.GoogleUser.info.sub,
      liveBroadcastContent: '',
    }
    this.loading.set("Loading...")
    if(this.isAuction(this.StageOneForm.get("VideoType")?.value)){
      contentRequestPayload.numbBidders = this.StageOneForm.get("NumBidders")?.value;
      contentRequestPayload.startingCost = this.StageOneForm.get("StartingCost")?.value;
    }
    this.contentService.createInDevelopmentContent(contentRequestPayload).subscribe({
      next: (data) => {
        this.contentService.addCreatedContent(data)
      },
      error: (error) => {
        this.alertService.addAlert(error, 'danger')
        this.loading.set(undefined)
      },
      complete: () => {
        this.alertService.addAlert("Content Created", 'success')
        this.activeModal.close('Content Successfully Created')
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
