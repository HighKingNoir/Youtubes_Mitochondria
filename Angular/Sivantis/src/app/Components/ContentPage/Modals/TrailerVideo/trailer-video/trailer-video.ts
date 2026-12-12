import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, HostListener, inject, Input, OnInit, signal, WritableSignal } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { UploadVideoInfoService } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../../Services/YoutubeAPI/youtube-apiservice';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-trailer-video',
  imports: [DatePipe, FormsModule],
  templateUrl: './trailer-video.html',
  styleUrl: './trailer-video.css',
})
export class TrailerVideo implements OnInit{
    public activeModal = inject(NgbActiveModal);
    private videoInfo = inject(UploadVideoInfoService);
    private youtubeAPI = inject(YoutubeAPIService);
    private alertService = inject(AlertService);
    private elementRef = inject(ElementRef);

  hasSelectedVideo = signal(false);
  selectedIndex = -1;
  uploadedVideos: WritableSignal<any[]> = signal([])
  private isScrollHandlerActive = false;
  searchQuery = '';
  submittedSearchQuery = ''
  hasSearched = signal(false);
  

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



  submitVideo(){
      this.videoInfo.setSelectedTrailerVideoInfo(this.uploadedVideos()[this.selectedIndex]);
      this.activeModal.close();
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
      error: (err:HttpErrorResponse) => {
        this.isScrollHandlerActive = true
        this.alertService.addAlert(err.error.message, "danger")
      },
      complete: () => {}
    }); 
  }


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
          this.getNextVideos()
        }
      }
    }
  }
}
