import { NgClass } from '@angular/common';
import { AfterViewInit, Component, computed, ElementRef, inject, linkedSignal, OnDestroy, signal, ViewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NgbTooltipModule, NgbDropdownModule, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { ConnectWalletService } from '../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { CompleteVideoRequestPayload, Content, ContentService, ReactivateContentRequestPayload } from '../../../../Services/Content/content-service';
import { GoogleAPIService } from '../../../../Services/GoogleApi/google-apiservice';
import { UploadVideoInfoService, EditRequestPayload } from '../../../../Services/UploadVideoInfo/upload-video-info-service';
import { UserService } from '../../../../Services/User/user-service';
import { YoutubeAPIService, YoutubeVideoResponse } from '../../../../Services/YoutubeAPI/youtube-apiservice';
import { PersonalWallet } from '../../../Modals/PersonalWallet/personal-wallet/personal-wallet';
import { FormateDatePipe } from '../../../Pipe/FormateDate.pipe';
import { NumberFormatPipe } from '../../../Pipe/number-format.pipe';
import { Confirmation, VideoConfirmation } from '../../../Modals/Confirmation/confirmation/confirmation';
import { MainVideo } from '../../Modals/MainVideo/main-video/main-video';
import { ImportYoutubeVideo } from '../../Modals/ImportYoutubeVideo/import-youtube-video/import-youtube-video';
import { EditVideo } from '../../Modals/EditVideo/edit-video/edit-video';
import { httpResource } from '@angular/common/http';
import { environment } from '../../../../../Environment/environment';
import { ChannelService } from '../../../../Services/Channel/channel-service';
import { ReactivateVideo } from '../../Modals/ReactivateVideo/reactivate-video/reactivate-video';

const ATHENA_URL = environment.BackendURL ;

@Component({
  selector: 'app-created-content-component',
  imports: [NumberFormatPipe, FormateDatePipe, NgClass, NgbDropdownModule],
  templateUrl: './created-content-component.html',
  styleUrl: './created-content-component.css',
})
export class CreatedContentComponent implements AfterViewInit, OnDestroy{
    private readonly googleAPIService = inject(GoogleAPIService);
    private userService = inject(UserService);
    private modalService = inject(NgbModal);
    private contentService = inject(ContentService)
    private connectWalletService = inject(ConnectWalletService);
    public alertService = inject(AlertService);
    private videoInfo = inject(UploadVideoInfoService);
    private youtubeAPI = inject(YoutubeAPIService);
    private channelService = inject(ChannelService)

  private readonly pageSize = 50;
  private goldHypeCount = this.channelService.goldHypeCount;
  private cyanHypeCount = this.channelService.cyanHypeCount;
  private redHypeCount = this.channelService.redHypeCount;
  private bronzeHypeCount = this.channelService.bronzeHypeCount; 

  User = toSignal(this.userService.userProfile$, { requireSync: true });  

  YoutubeLogo = "assets/YoutubeLogo.png"
  newContent = toSignal(this.contentService.newContentCreated$);

  cursorState = signal<{ activeDate?: string; createdDate?: string }>({});

  contentResource = httpResource<Content[]>(() => {
    const cursor = this.cursorState();
    const params: Record<string, string> = {};

    if (cursor.activeDate && cursor.createdDate) {
      params['activeDate'] = cursor.activeDate;
      params['createdDate'] = cursor.createdDate;
    }

    return {
      url: `${ATHENA_URL}Content/Created`, 
      params
    };
  });


 createdContent = linkedSignal({
  // 1. Combine both reactive sources into a single object
  source: () => ({
    item: this.newContent(),
    page: this.contentResource.value()
  }),
  computation: (source, previous): Content[] => {
    let list = previous?.value ?? [];

    // 2. Handle new page fetched from httpResource
    if (source.page && source.page !== previous?.source?.page) {
      list = [...list, ...source.page];
    }

    // 3. Handle single real-time video created via service
    if (source.item && source.item !== previous?.source?.item) {
        list = [source.item, ...list];
    }

    return list;
  }
});

  hasMoreContent = computed(() => {
    const items = this.contentResource.value();
    if (!items) return true;
    return items.length >= this.pageSize;
  });


  loadNextPage() {
    if (this.contentResource.isLoading() || !this.hasMoreContent()) return;

    const items = this.createdContent();
    if (!items || items.length === 0) return;

    const lastItem = items[items.length - 1];

    this.cursorState.set({
      activeDate: lastItem.activeDate,
      createdDate: lastItem.createdDate,
    });
  }

  @ViewChild('scrollSentinel') scrollSentinel!: ElementRef<HTMLElement>;
  private observer?: IntersectionObserver;

  ngAfterViewInit() {
    this.observer = new IntersectionObserver(
      ([entry]) => entry.isIntersecting && this.loadNextPage(),
      { rootMargin: '200px' }
    );
    this.observer.observe(this.scrollSentinel.nativeElement);
  }

  ngOnDestroy() {
    this.observer?.disconnect();
  }


  isLoggedIn():boolean {
    return this.googleAPIService.isLoggedIn()
  }

  LinkYoutube(){
    this.googleAPIService.getYoutubeAccount();
  }

  editVideo(video: Content) {
    const modalRef = this.modalService.open(EditVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
    modalRef.componentInstance.video = video
    modalRef.result.then(result => {
      if(result === 'Content Successfully Edited'){
        const editedVideo:EditRequestPayload = this.videoInfo.getEditedVideo()
        this.createdContent.update((currentVideos: Content[]) =>
          currentVideos.map(item =>
            item.contentId === editedVideo.contentID
              ? {
                  ...item,
                  contentName: editedVideo.contentName,
                  description: editedVideo.description,
                  youtubeTrailerVideoID: editedVideo.youtubeTrailerVideoID
                }
              : item 
          )
        );
      }
    })
  }

  completeVideo(video: Content){
    if(this.googleAPIService.isLoggedIn()){
      this.youtubeAPI.fetchLatestYouTubeVideos().subscribe((fetchedVideos: YoutubeVideoResponse)  => {
        this.videoInfo.setYoutubeAllVideoInfo(fetchedVideos.items)
        const modalRef = this.modalService.open(MainVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
        modalRef.componentInstance.nextPageToken = fetchedVideos.nextPageToken
        modalRef.componentInstance.toComplete = true
        modalRef.result.then(result => {
          if(result === 'continue'){
            const mainVideo = this.videoInfo.getSelectedMainYoutubeVideoInfo()
            if(mainVideo.status.privacyStatus !== "private"){
              this.alertService.addAlert("The Selected Video doesn't have it's privacy status set to 'private'.", 'danger')
            }
            else if(this.lessThan10Minutes(mainVideo.contentDetails.duration)){
              this.alertService.addAlert("The Selected Video is less than 10 minutes long.", 'danger')
            }
            else{
              const completeVideoRequestPayload:CompleteVideoRequestPayload = {
                contentID: video.contentId,
                privacyStatus: mainVideo.status.privacyStatus,
                duration: mainVideo.contentDetails.duration,
                youtubeMainVideoID: mainVideo.id
              }
              this.contentService.completeVideo(completeVideoRequestPayload).subscribe({
                next: () => {
                  this.createdContent.update((currentVideos: Content[]) =>
                    currentVideos.map(v =>
                      v.contentId === video.contentId
                        ? {
                            ...v,
                            isComplete: true,
                          }
                        : v 
                    )
                  )
                },
                error: (error) => {
                  this.alertService.addAlert(error, 'danger')
                },
                complete: () => {
                  this.alertService.addAlert("Content Completed", 'success')
                }
              })
            }
          }
        })
      });
    }
    else {
      this.alertService.addAlert("Sign into your Youtube account to view your videos", "danger")
    }
  }

  reactivateVideo(video: Content){
    if(video.contentEnum != "Inactive"){
      this.alertService.addAlert("To Reactive, this content must be Inactive", 'danger')
    }
    else if(video.contentType == "Sports" || video.contentType == "Concerts" ){
      this.alertService.addAlert("Cannot reactive a video set as Sports or Concerts", 'danger')
    }
    else{
      const modalRef = this.modalService.open(ReactivateVideo, {size: 'md', scrollable: true,centered: true , animation: false})
      modalRef.componentInstance.video = video
      modalRef.result.then(result => {
        if(result === 'continue'){
          const rerelease = this.videoInfo.getRereleaseInfo()
          const newReleaseDate = rerelease.releaseDate;
          const reactivateContentRequestPayload:ReactivateContentRequestPayload = {
            contentID: video.contentId,
            releaseDate: newReleaseDate,
            numbBidders: rerelease.numbBidders,
            startingCost: rerelease.startingCost
          }
          const releaseDateString: string = `${newReleaseDate.year}-${newReleaseDate.month}-${newReleaseDate.day}`;
          this.contentService.reactivateVideo(reactivateContentRequestPayload).subscribe({
            next: () => {
              const contentEnum = this.isAuction(video.contentEnum) ? "PendingConfirmation" : "Active"
              this.createdContent.update((currentVideos: Content[]) =>
                currentVideos.map(v =>
                  v.contentId === video.contentId
                    ? {
                        ...v,
                        contentEnum: contentEnum,
                        releaseDate: releaseDateString,
                        hype: 0,
                        buyers: [],
                      }
                    : v 
                )
              )
            },
            error: (error) => {
              this.alertService.addAlert(error, 'danger')
            },
            complete: () => {
              this.alertService.addAlert("Content Reactivated", 'success')
            }
          })
        }
      })
    } 
  }

  viewPage(contentID:string, contentType: string){
    if(this.isAuction(contentType)){
      window.open(`/Auction/${contentID}`, '_blank');
    }
    else{
      window.open(`/Buy/${contentID}`, '_blank');
    }
  }

  deleteVideo(video: Content){
    if(video.contentEnum != "Inactive"){
      this.alertService.addAlert("Content must be Inactive to delete", 'danger')
    }
    else{
      const videoConfirmation:VideoConfirmation = {
        contentName: video.contentName,
        description: video.description,
        thumbnail: video.thumbnail,
      }
      const modalRef = this.modalService.open(Confirmation, {size: 'md', scrollable: true,centered: true , animation: false})
      modalRef.componentInstance.message = "Are you sure you want to Delete this video?"
      modalRef.componentInstance.videoConfirmation = videoConfirmation
      modalRef.result.then(result => {
        if(result === 'continue'){
          this.contentService.deleteCreatedContent(video.contentId).subscribe({
            next: () => {
              this.createdContent.update((currentVideos: Content[]) => 
                currentVideos.filter(v => v.contentId !== video.contentId)
              );
            },
            error: (error) => {
              this.alertService.addAlert(error, 'danger')
            },
            complete: () => {
              this.alertService.addAlert("Content Deleted", 'success')
            }
          })
        }
      })
    }
  }
  
  

  isAuction(contentType:string):boolean{
    return contentType === "Invention" || contentType === "Innovation";
  }

  getHypeClass(hypeCount: number) {
    if (hypeCount >= this.goldHypeCount) return 'hype-level-5'; // Top Tier (Gold)
    if (hypeCount >= this.cyanHypeCount) return 'hype-level-4';
    if (hypeCount >= this.redHypeCount) return 'hype-level-3';
    if (hypeCount >= this.bronzeHypeCount) return 'hype-level-2';
    return 'hype-level-1';
  } 

  getStatusClass(status: string, isComplete: boolean) {
    switch (status) {
      case 'Active':
        if(isComplete){
          return 'status-green';
        }
        return 'status-yellow';
      case 'InProgress':
        return 'status-purple'
      case 'PendingConfirmation':
        return 'status-red'
      case 'PendingReactivation':
        return 'status-red'
      default:
        return 'status-grey';
    }
  }

  getStatus(status: string, isComplete: boolean) {
    switch (status) {
      case 'Active':
        if(isComplete){
          return 'Active';
        }
        return 'In Development';
      case 'InProgress':
        return 'In Progress'
      case 'PendingConfirmation':
        return 'Sending Blockchain Call'
      case 'PendingReactivation':
        return 'Sending Blockchain Call'
      default:
        return 'Inactive';
    }
  }


  importYoutubeVideo(){
    if(this.User().personalWallet === null){
      this.modalService.open(PersonalWallet, { size: 'md', scrollable: true, centered: true , animation: false, }).result.then((result) => {
        if(result === "connecting Wallet"){
          this.connectWalletService.connectAccount().then(() => {
            const isConnected = this.connectWalletService.isConnected()
            if(isConnected){
              this.modalService.open(PersonalWallet, { size: 'md', scrollable: true, centered: true , animation: false}).result.then(result => {
                if(result === "personal wallet connected"){
                  this.alertService.addAlert("Wallet Successfully Set", 'success')
                  this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
                }
                else if(result === "connecting Wallet"){
                  this.importYoutubeVideo()
                }
                else {
                  this.alertService.addAlert(result, "danger")
                }
              })
            }
            else{
              this.importYoutubeVideo()
            }
          });
        } 
        else{
          if(result === "personal wallet connected"){
            this.alertService.addAlert("Wallet Successfully Set", 'success')
            this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true , keyboard: false, backdrop: 'static', animation: false, });
          }
          else if(result === "Use Another Wallet"){
            this.importYoutubeVideo()
          }
          else {
            this.alertService.addAlert(result, "danger")
          }
        }
      })
    }else{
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


}
