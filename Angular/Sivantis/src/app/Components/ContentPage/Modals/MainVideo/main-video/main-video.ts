import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, HostListener, inject, Input, OnInit, signal, WritableSignal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { UploadVideoInfoService } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../../Services/YoutubeAPI/youtube-apiservice';
import { ImportYoutubeVideo } from '../../ImportYoutubeVideo/import-youtube-video/import-youtube-video';
import { Confirmation } from '../../../../Modals/Confirmation/confirmation/confirmation';
import { CompleteVideo } from '../../CompleteVideo/complete-video/complete-video';

@Component({
  selector: 'app-main-video',
  imports: [DatePipe, FormsModule],
  templateUrl: './main-video.html',
  styleUrl: './main-video.css',
})
export class MainVideo implements OnInit{
  public activeModal = inject(NgbActiveModal);
  private modalService = inject(NgbModal);
  private videoInfo = inject(UploadVideoInfoService);
  private youtubeAPI = inject(YoutubeAPIService);
  private alertService = inject(AlertService);
  private elementRef = inject(ElementRef);

  private isScrollHandlerActive = false;
  hasSelectedVideo = signal(false);
  selectedIndex = -1;
  uploadedVideos: WritableSignal<any[]> = signal([])
  isChecked = signal(false);;
  searchQuery = '';
  submittedSearchQuery = ''
  hasSearched = signal(false);

  @Input() toComplete = false
  @Input() nextPageToken?: string

  constructor(){
    this.uploadedVideos.set(this.videoInfo.getYoutubeAllVideoInfo().map(item => {
      return {
        videoId: item.id.videoId,
        description: item.snippet.description,
        publishTime: item.snippet.publishTime,
        thumbnails: item.snippet.thumbnails,
        title: item.snippet.title
        };
      })
    );
  }

  ngOnInit(): void {
    this.isScrollHandlerActive = true
  }
    

  selectVideo(index: number) {
      this.selectedIndex = index;
      this.hasSelectedVideo.set(true);
  }
    
  search() {
    this.submittedSearchQuery = this.searchQuery
    this.youtubeAPI.fetchSearchedYouTubeVideos(this.submittedSearchQuery ,this.nextPageToken).subscribe({
      next: (data:YoutubeVideoResponse) => {
        const newData = data.items.map(item => {
          return {
            videoId: item.id.videoId,
            description: item.snippet.description,
            publishTime: item.snippet.publishTime,
            thumbnails: item.snippet.thumbnails,
            title: item.snippet.title
          };
        });
        this.hasSearched.set(true)
        this.uploadedVideos.set(newData)
        this.nextPageToken = data.nextPageToken
        this.isScrollHandlerActive = true
      },
      error: (err) => {
        this.isScrollHandlerActive = true
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {}
    }); 
  }

  back(){
    this.activeModal.close('back')
    if(!this.toComplete){
      this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
    }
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

  handleCheckboxClick() {
    this.uploadedVideos.set([])
    this.nextPageToken = undefined
    if(this.isChecked()){
      this.getNextVideos()
      this.isChecked.set(false)
    }
    else{
      this.getNextBroadcast()
      this.isChecked.set(true)
    }
  }

  submitVideo(){
    this.youtubeAPI.fetchYoutTubeVideoByID(this.uploadedVideos()[this.selectedIndex].videoId).subscribe(video =>{
      if(this.toComplete){
        this.videoInfo.setSelectedMainYoutubeVideoInfo(video.items[0]);
        const modalRef = this.modalService.open(Confirmation, {size: 'md', scrollable: true,centered: true , animation: false})
        modalRef.componentInstance.message = "Are you sure you want to use this video?"
        modalRef.componentInstance.youtubeVideoInfo = video.items[0]
        modalRef.result.then(result => {
          if(result === 'continue'){
            this.activeModal.close(result)
          }
        })
      }
      else{
        if(video.items[0].status.privacyStatus !== "private"){
          this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, })
            .componentInstance.mistake = "The Selected Video doesn't have it's privacy status set to 'private'."
          this.activeModal.close();
        }
        else if(video.items[0].snippet.liveBroadcastContent === 'none' && this.lessThan10Minutes(video.items[0].contentDetails.duration)){
          this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, })
            .componentInstance.mistake = "The Selected Video is less than 10 minutes long."
          this.activeModal.close();
        }
        else if(video.items[0].snippet.liveBroadcastContent === 'live' && video.items[0].snippet.liveBroadcastContent === 'completed '){
          this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, })
            .componentInstance.mistake = "The Selected Livestream must be set to 'upcoming'."
          this.activeModal.close();
        }
        else{
          this.videoInfo.setYoutubeAllVideoInfo(this.uploadedVideos())
          this.videoInfo.setSelectedMainYoutubeVideoInfo(video);
          this.modalService.open(CompleteVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, animation: false, backdrop: 'static' });
          this.activeModal.close();
        }
      }
    })
  }

  getNextVideos(){
    if(this.hasSearched()){
      this.youtubeAPI.fetchSearchedYouTubeVideos(this.submittedSearchQuery ,this.nextPageToken).subscribe({
        next: (data:YoutubeVideoResponse) => {
          const newData = data.items.map(item => {
            return {
              videoId: item.id.videoId,
              description: item.snippet.description,
              publishTime: item.snippet.publishTime,
              thumbnails: item.snippet.thumbnails,
              title: item.snippet.title
            };
          });
          this.uploadedVideos.update(existingVideos => [...existingVideos, ...newData]);
          this.nextPageToken = data.nextPageToken
          this.isScrollHandlerActive = true
        },
        error: (err:HttpErrorResponse) => {
          this.isScrollHandlerActive = true
          this.alertService.addAlert(err.error.message, "danger")
        },
        complete: () => {}
      }); 
    }
    else{
      this.youtubeAPI.fetchLatestYouTubeVideos(this.nextPageToken).subscribe({
      next: (data:YoutubeVideoResponse) => {
        const newData = data.items.map(item => {
          return {
            videoId: item.id.videoId,
            description: item.snippet.description,
            publishTime: item.snippet.publishTime,
            thumbnails: item.snippet.thumbnails,
            title: item.snippet.title
          };
        });
        this.uploadedVideos.update(existingVideos => [...existingVideos, ...newData]);
        this.nextPageToken = data.nextPageToken
        this.isScrollHandlerActive = true
      },
      error: (err:HttpErrorResponse) => {
        this.isScrollHandlerActive = true
        this.alertService.addAlert(err.error.message, "danger")
      },
      complete: () => {}
    }); 
    }
    
  }

  getNextBroadcast(){
    this.youtubeAPI.fetchLatestLiveYouTubeVideos(this.nextPageToken).subscribe({
      next: (data:YoutubeVideoResponse) => {
        const newData = data.items.map(item => {
          return {
            videoId: item.id,
            description: item.snippet.description,
            publishTime: item.snippet.publishTime,
            thumbnails: item.snippet.thumbnails,
            title: item.snippet.title
          };
        });
        this.uploadedVideos.update(existingVideos => [...existingVideos, ...newData]);
        this.nextPageToken = data.nextPageToken
        this.isScrollHandlerActive = true
      },
      error: (err:HttpErrorResponse) => {
        this.isScrollHandlerActive = true
        this.alertService.addAlert(err.error.message, "danger")
      },
      complete: () => {}
    }); 
  }

//   {
//     "code": 403,
//     "message": "The user is not enabled for live streaming.",
//     "errors": [
//         {
//             "message": "The user is not enabled for live streaming.",
//             "domain": "youtube.liveBroadcast",
//             "reason": "liveStreamingNotEnabled",
//             "extendedHelp": "https://www.youtube.com/features"
//         }
//     ]
// }

  @HostListener('scroll', ['$event'])
  onScroll(event: any) {
    if (this.isScrollHandlerActive) {
      const scrollableContent = this.elementRef.nativeElement.querySelector('.modal-body');
      const windowHeight = 'innerHeight' in window ? window.innerHeight : document.documentElement.offsetHeight;
      const docHeight = scrollableContent.scrollHeight;
      const windowBottom = scrollableContent.scrollTop + windowHeight;

      if (windowBottom >= docHeight - 50) {
        this.isScrollHandlerActive = false; // Disable the event handler while loading data
        if(this.nextPageToken){
          if(this.isChecked()){
            this.getNextBroadcast()
          }
          else{
            this.getNextVideos()
          }
        }
      }
    }
  }
}
