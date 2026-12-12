import { AfterViewInit, Component, computed, ElementRef, inject, linkedSignal, OnDestroy, OnInit, resource, Signal, signal, viewChild, ViewChild } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { AuthenticationService } from '../../../../../Services/Authentication/authentication-service';
import { UserService } from '../../../../../Services/User/user-service';
import { PriceFeedService } from '../../../../../Services/Blockchain/PriceFeed/price-feed-service';
import { PaymentService, PaymentWithContent } from '../../../../../Services/Payment/payment-service';
import { environment } from '../../../../../../Environment/environment';
import { Content, ContentService } from '../../../../../Services/Content/content-service';
import { HttpParams, httpResource } from '@angular/common/http';
import { NgClass } from '@angular/common';
import { RouterLink, ActivatedRoute } from '@angular/router';
import { NgbDropdownModule, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { ConnectWalletService } from '../../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { Channel, ChannelPaymentRequestPayload, ChannelService } from '../../../../../Services/Channel/channel-service';
import { FormateDatePipe } from '../../../../Pipe/FormateDate.pipe';
import { NumberFormatPipe } from '../../../../Pipe/number-format.pipe';
import { FundChannel } from '../../../../Modals/FundChannel/fund-channel/fund-channel';
import { Confirmation, VideoConfirmation } from '../../../../Modals/Confirmation/confirmation/confirmation';
import { RefundContent } from '../../../../Modals/RefundContent/refund-content/refund-content';
import { ReportVideo } from '../../../../Modals/ReportVideo/report-video/report-video';
import { ChannelServiceContract } from '../../../../../Services/Blockchain/SmartContracts/Channel/channel-service-contract';
import { of, from, switchMap, map } from 'rxjs';
import { EditChannel } from '../../../Modals/EditChannel/edit-channel/edit-channel';
import { EditStreamerInfo } from '../../../Modals/EditStreamerInfo/edit-streamer-info/edit-streamer-info';
import { LandingPageSidebar } from '../../../landing-page-sidebar/landing-page-sidebar';

const ATHENA_URL = environment.BackendURL ;
@Component({
  selector: 'app-channel-page',
  imports: [NgClass, RouterLink, NumberFormatPipe, FormateDatePipe, NgbDropdownModule],
  templateUrl: './channel-page.html',
  styleUrl: './channel-page.css',
})
export class ChannelPage implements AfterViewInit, OnInit, OnDestroy{
    private modalService = inject(NgbModal);
    private userService = inject(UserService); 
    private channelService = inject(ChannelService); 
    private route = inject(ActivatedRoute);
    private connectWalletService = inject(ConnectWalletService);
    private alertService = inject(AlertService);
    private authService = inject(AuthenticationService);
    private channelServiceContract = inject(ChannelServiceContract)
    private priceFeed = inject(PriceFeedService);
    private paymentService = inject(PaymentService);
 
    sidebar = viewChild(LandingPageSidebar);

    private channelName = toSignal(
      this.route.paramMap.pipe(map(params => params.get('name') ?? '')),
      { requireSync: true }
    );
 
    cursorState = linkedSignal<string, { paymentDate?: string }>({
      source: this.channelName,
      computation: () => ({})
    });
 
    readonly pageSize = 50;
    isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
    User = toSignal(this.userService.userProfile$, { requireSync: true });  
    MANA_PRICE = toSignal(this.priceFeed.getPrice(), { initialValue: 0 });
 
    private goldHypeCount = this.channelService.goldHypeCount;
    private cyanHypeCount = this.channelService.cyanHypeCount;
    private redHypeCount = this.channelService.redHypeCount;
    private bronzeHypeCount = this.channelService.bronzeHypeCount; 
 
    channelResource = httpResource<Channel>(() => {
      let params = new HttpParams();
      params = params.set('channelName', this.channelName());
  
      return {
        url: environment.BackendURL + `Unrestricted/Channel`, 
        params
      };
    });
 
    private channelBalanceResource = rxResource({
      params: () => this.channelResource.value()?.channelId,
 
      stream: ({ params: channelId }) => {
        if (!channelId) return of(0);
        return from(this.channelServiceContract.callGetChannelBalance(channelId)).pipe(
          switchMap((balance) => {
            if (!balance) return of(0);
 
            return this.channelService.getChannelPendingManaAmount(channelId).pipe(
              map((manaAmount: number) => balance - manaAmount)
            );
          })
        );
      }
    });
 
  channelBalance = computed(() => this.channelBalanceResource.value() ?? 0);
 
  isOwner = linkedSignal({
    source: () => ({
      user: this.User(),
      channel: this.channelResource.value()
    }),
    computation: ({ user, channel }) => {
      if (!user?.userId || !channel?.ownerId) {
        return false;
      }
      return user.userId === channel.ownerId;
    }
  });
 
    subscriptionResource = httpResource<boolean>(() => {
      const isLoggedIn = this.isLoggedIn();
      const channelId = this.channelResource.value()?.channelId;
 
      if (!isLoggedIn || !channelId) {
        return undefined;
      }
 
      return {
        url: `${environment.BackendURL}Channel/Subscription/Exist`,
        params: new HttpParams().set('channelId', channelId)
      };
    });
 
    isSubscribed = linkedSignal(() => this.subscriptionResource.value() ?? false);
  
 
    purchaseResource = httpResource<PaymentWithContent[]>(() => {
        const cursor = this.cursorState();
        let params = new HttpParams();
        params = params.set('channelName', this.channelName());   
        if (cursor.paymentDate) {
         params = params.set('paymentDate', cursor.paymentDate);  
        }
    
        return {
          url: `${ATHENA_URL}Unrestricted/Purchased`,
          params
        };
      });
    
      purchases = linkedSignal<
        { page: PaymentWithContent[] | undefined; name: string },
        PaymentWithContent[]
      >({
        source: () => ({ page: this.purchaseResource.value(), name: this.channelName() }),
        computation: (src, previous): PaymentWithContent[] => {
          const sameChannel = previous?.source.name === src.name;
          let list = sameChannel ? (previous?.value ?? []) : [];
 
          if (src.page && (!sameChannel || src.page !== previous?.source.page)) {
            list = [...list, ...src.page];
          }
 
          return list;
        }
      });
    
  hasMoreContent = computed(() => {
    const items = this.purchaseResource.value();
    if (!items) return true; 
    return items.length >= this.pageSize;
  });
 
  loadNextPage() {
    if (this.purchaseResource.isLoading() || !this.hasMoreContent()) return;
 
    const items = this.purchases();
    if (!items || items.length === 0) return;
 
    const lastItem = items[items.length - 1];
 
    if (lastItem.paymentDate) {
      this.cursorState.set({
        paymentDate: lastItem.paymentDate
      });
    }
  }
 
  @ViewChild('scrollSentinel') scrollSentinel!: ElementRef<HTMLElement>;
  private observer?: IntersectionObserver;
 
  ngAfterViewInit() {
    this.observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          this.loadNextPage();
        }
      },
      { rootMargin: '225px' } 
    );
 
    if (this.scrollSentinel?.nativeElement) {
      this.observer.observe(this.scrollSentinel.nativeElement);
    }
  }
 
  ngOnInit(): void {
    this.priceFeed.connect()
  }
 
 
  ngOnDestroy() {
    this.priceFeed.disconnect();
    this.observer?.disconnect();
  }
 
    getHypeClass(hypeCount: number) {
      if (hypeCount >= this.goldHypeCount) return 'hype-level-5'; // Top Tier (Gold)
      if (hypeCount >= this.cyanHypeCount) return 'hype-level-4';
      if (hypeCount >= this.redHypeCount) return 'hype-level-3';
      if (hypeCount >= this.bronzeHypeCount) return 'hype-level-2';
      return 'hype-level-1';
    } 
 
 
   openFundChannel(){
    const modelRef = this.modalService.open(FundChannel, {size: 'sm', scrollable: true,centered: true , animation: false})
    modelRef.componentInstance.channelId = this.channelResource.value()!.channelId
    modelRef.componentInstance.channelName = this.channelResource.value()!.channelName
    modelRef.result.then(result => {
      if(result === "connecting Wallet"){
        this.connectWalletService.connectAccount().then(() => {
          const modelRef = this.modalService.open(FundChannel, { size: 'sm', scrollable: true, centered: true , animation: false})
          modelRef.componentInstance.channelId = this.channelResource.value()!.channelId
          modelRef.componentInstance.channelName = this.channelResource.value()!.channelName
          modelRef.result.then(result => {
            if(result === "Funding successful"){
              this.alertService.addAlert("Channel Successfully Funded", 'success')
            }
            else if(result === "Funding failed"){
              this.alertService.addAlert("Failed to Fund Channel", "danger")
            }
            else if(result === "connecting Wallet"){
              this.openFundChannel()
            }
          })
        });
      } 
      else {
        if(result === "Funding successful"){
          this.alertService.addAlert("Channel Successfully Funded", 'success')
        }
        else if(result === "Funding failed"){
          this.alertService.addAlert("Failed to Fund Channel", "danger")
        }
      }
    })  
  }
 
  redirectToStream(platform: string, to: string){
    let url = ''
    switch(platform){
      case 'Youtube':
        url = "https://www.youtube.com/channel/"
        break
      case 'Twitch':
        url = "https://www.twitch.tv/"
        break
      case "Kick":
        url = "https://kick.com/"
        break
    }
    window.open(`${url}${to}`, '_blank');
  }
 
  editChannel(){
    const modelRef = this.modalService.open(EditChannel, {size: 'lg', scrollable: true,centered: true , animation: false})
    modelRef.componentInstance.channel = this.channelResource.value()!
    modelRef.result.then((result) => {
      if(result === 'success'){
        this.channelService.userChannels$.subscribe((channels) => {
          const updatedChannel = channels.find(channel => channel.channelId === this.channelResource.value()!.channelId);
          if (updatedChannel) {
            this.channelResource.set(updatedChannel);
          }
        })
      }
    })
  }
 
  editStreamInfo(){
    const modelRef = this.modalService.open(EditStreamerInfo, {size: 'md', scrollable: true,centered: true , animation: false})
    modelRef.componentInstance.streamerInfo = this.channelResource.value()!.streamerInfo
    modelRef.componentInstance.channelName = this.channelResource.value()!.channelName
    modelRef.result.then((result) => {
      if(result === 'success'){
        
      }
    })
  }
 

  hasBanner(): boolean {
    return !!this.channelResource.value()?.channelBanner;
  }
 
  watchTrailer(trailerId: string){
    window.open(`https://www.youtube.com/watch?v=${trailerId}`, '_blank');
  }
 
  watchVideo(videoId: string){
    window.open(`https://www.youtube.com/watch?v=${videoId}`, '_blank');
  }
 
 
  openCancelModal(payment: PaymentWithContent, index: number){
    const refundManaAmount = payment.manaAmount
    const modalRef = this.modalService.open(RefundContent, {size: 'sm', scrollable: true,centered: true , animation: false})
    modalRef.componentInstance.refundManaAmount = refundManaAmount;
    modalRef.result.then(result => {
      if(result === "refund content"){
        this.cancelPurchase(payment, index)
      }
    })
  }
 
  cancelPurchase(payment: PaymentWithContent, index: number){
    const channelPaymentRequest: ChannelPaymentRequestPayload = {
      channelId: this.channelResource.value()!.channelId,
      contentId: payment.contentId,
      
    }
      this.channelService.refundChannelContent(channelPaymentRequest).subscribe({
        next: () => {},
        error: (error) => {
          this.alertService.addAlert(error, 'danger')
        },
        complete: () => {
          this.purchases.update((items) =>
          items.map((item) =>
            item.contentId === payment.contentId
              ? { ...item, status: 'RefundedPurchase' }
              : item
          )
        );
          this.alertService.addAlert("Cancellation Successful", 'success')
        }
      })
 
  }
 
  reportVideo(contentID: string){
    const modalRef = this.modalService.open(ReportVideo, { size: 'md', scrollable: true, animation: false, centered: true });
    modalRef.componentInstance.contentID = contentID
  }
 
  deleteVideo(video: Content){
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
          this.paymentService.deletePurchase(video.contentId, this.channelResource.value()!.channelId).subscribe({
            next: () => {
              this.purchases.update((items) => 
                items.filter((item) => item.contentId !== video.contentId)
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
 
  subscribe(){
    if(this.isLoggedIn()){
        if(this.isSubscribed()){
          this.channelService.unsubscribe(this.channelResource.value()!.channelId).subscribe({
            next: () => {
              this.isSubscribed.set(false);
              this.sidebar()?.removeChannel(this.channelResource.value()!.channelId);
            },
            error: (err) => {
              this.alertService.addAlert("Error Subscribing", 'danger')
            },
            complete: () => {
    
            }
          })
      } else{
          this.channelService.subscribe(this.channelResource.value()!.channelId).subscribe({
            next: () => {
              this.isSubscribed.set(true);
              this.sidebar()?.addChannel(this.channelResource.value()!);
            },
            error: (err) => {
              this.alertService.addAlert("Error Unsubscribing", 'danger')
            },
            complete: () => {
 
            }
          })
        }
    }
    else{
      this.alertService.addAlert("Must be logged in to Subscribe.", 'danger')
    }
  }
 
 
}
 