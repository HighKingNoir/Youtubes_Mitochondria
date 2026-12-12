import { Component, inject, Input, OnInit, signal, WritableSignal } from '@angular/core';
import { TrailerVideo } from '../../TrailerVideo/trailer-video/trailer-video';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../../Services/YoutubeAPI/youtube-apiservice';

import { ReactiveFormsModule, FormBuilder, FormGroup, FormControl, Validators, ValidatorFn, AbstractControl, ValidationErrors } from '@angular/forms';
import { NgbActiveModal, NgbModal, NgbTooltipModule } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { Content, ContentService } from '../../../../../Services/Content/content-service';
import { GoogleAPIService } from '../../../../../Services/GoogleApi/google-apiservice';
import { UploadVideoInfoService, EditRequestPayload } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';

@Component({
  selector: 'app-edit-video',
  imports: [ReactiveFormsModule, NgbTooltipModule],
  templateUrl: './edit-video.html',
  styleUrl: './edit-video.css',
})
export class EditVideo implements OnInit{
  public activeModal = inject(NgbActiveModal);
  private modalService = inject(NgbModal);
  private videoInfo = inject(UploadVideoInfoService);
  private contentService = inject(ContentService); 
  private youtubeAPI = inject(YoutubeAPIService);
  private formBuilder = inject(FormBuilder);
  public alertService = inject(AlertService);
  private readonly googleAPIService = inject(GoogleAPIService);

  @Input() video!: Content
  currentTitleLength = signal(0);
  trailerID = signal('');
  showTitleCounter = signal(false);
  currentDescriptionLength = signal(0);
  showDescriptionCounter = signal(false);;
  trailerMessage: WritableSignal<string | undefined> = signal(undefined)
  JWT: string = window.localStorage.getItem('token') || '{}'
  
  EditVidoForm: FormGroup;
  
  constructor(){
    this.EditVidoForm = this.formBuilder.group({
      Description: new FormControl('', [Validators.required]), // Remove square brackets
      VideoTitle: new FormControl('', [Validators.required]), // Remove square brackets
    });
  }

  ngOnInit(): void {
    this.trailerID.set(this.video.youtubeTrailerVideoID)
    this.EditVidoForm.get('Description')?.setValue(this.video.description)
    this.EditVidoForm.get('VideoTitle')?.setValue(this.video.contentName)
  }

  swapTrailer(){
    if(this.googleAPIService.isLoggedIn()){
       this.youtubeAPI.fetchLatestYouTubeVideos().subscribe((fetchedVideos: YoutubeVideoResponse) => {
      this.videoInfo.setYoutubeAllVideoInfo(fetchedVideos.items)
      this.modalService.open(TrailerVideo, { size: 'lg', scrollable: true, keyboard: false, animation: false, backdrop: 'static' }).result.then(() =>{
        const newTrailerId = this.videoInfo.getSelectedTrailerYoutubeVideoInfo().videoId
        if(newTrailerId == this.trailerID()){
          return
        }
        this.trailerID.set(newTrailerId)
        if(this.trailerID()){
          this.youtubeAPI.fetchYoutTubeVideoByID(this.trailerID()).subscribe((video: YoutubeVideoResponse) =>{
            if(video.items[0].status.privacyStatus === "private"){
              this.trailerMessage.set("This trailer is set to private. Consider setting your trailer to 'public' to allow everyone to view it.")
            }
            else{
              this.trailerMessage.set(undefined)
            }
          })
        }});
      });
    }
    else{
      this.trailerMessage.set("Login to your Youtube account to get your trailer.")
    }
  }





  /*
  Creates a new video
    On success, Creates a new content entity with content type set to Active
    On failure, N/A
  */
  submit(){
    const editRequestPayload: EditRequestPayload = {
      contentID: this.video.contentId,
      contentName: this.EditVidoForm.get("VideoTitle")?.value,
      description: this.EditVidoForm.get("Description")?.value,
      youtubeTrailerVideoID: this.trailerID(),
    }
    this.contentService.editVideo(editRequestPayload).subscribe({
      next: () => {
      },
      error: (error) => {
        this.alertService.addAlert(error, 'danger')
      },
      complete: () => {
        this.videoInfo.setEditedVideo(editRequestPayload);
        this.alertService.addAlert("Content Edited", 'success')
        this.activeModal.close('Content Successfully Edited')
      }
    })

    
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
