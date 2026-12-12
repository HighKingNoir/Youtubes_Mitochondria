import { Component, inject, Input } from '@angular/core';
import { NgbActiveModal, NgbModal, NgbTooltipModule } from '@ng-bootstrap/ng-bootstrap';
import { GoogleAPIService } from '../../../../../Services/GoogleApi/google-apiservice';
import { UserService } from '../../../../../Services/User/user-service';
import { toSignal } from '@angular/core/rxjs-interop';
import { UploadVideoInfoService } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../../Services/YoutubeAPI/youtube-apiservice';
import { VideoInDevelopment } from '../../VideoInDevelopment/video-in-development/video-in-development';
import { MainVideo } from '../../MainVideo/main-video/main-video';

@Component({
  selector: 'app-import-youtube-video',
  imports: [NgbTooltipModule],
  templateUrl: './import-youtube-video.html',
  styleUrl: './import-youtube-video.css',
})
export class ImportYoutubeVideo {
  public activeModal = inject(NgbActiveModal);
  private modalService = inject(NgbModal);
  private userService = inject(UserService);
  private videoInfo = inject(UploadVideoInfoService);
  private youtubeAPI = inject(YoutubeAPIService);
  private googleAPIService = inject(GoogleAPIService);

  SivantisToken = "assets/SivantisToken.png"

  @Input() mistake?: string;
  
  User = toSignal(this.userService.userProfile$, { requireSync: true });

  isLoggedIn():boolean {
    return this.googleAPIService.isLoggedIn()
  }

    videoInDevelopment(){
      if(this.isLoggedIn()){
        this.youtubeAPI.fetchLatestYouTubeVideos().subscribe(fetchedVideos => {
          this.videoInfo.setYoutubeAllVideoInfo(fetchedVideos)
          this.activeModal.close('Close click');
          this.modalService.open(VideoInDevelopment, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
        });
      }
      else{
        this.mistake = "You must link your Youtube channel before you can proceed. If linked, Refresh Page."
      }
      
    }

    importYoutubeVideo(){
      if(this.isLoggedIn()){
        this.youtubeAPI.fetchLatestYouTubeVideos().subscribe((fetchedVideos: YoutubeVideoResponse) => {
          this.videoInfo.setYoutubeAllVideoInfo(fetchedVideos.items)
          this.activeModal.close('Close click');
          const modalRef = this.modalService.open(MainVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
          modalRef.componentInstance.nextPageToken = fetchedVideos.nextPageToken
        });
      }
      else{
        this.mistake = "You must link your Youtube channel before you can proceed. If linked, Refresh Page."
      }
    }
}
