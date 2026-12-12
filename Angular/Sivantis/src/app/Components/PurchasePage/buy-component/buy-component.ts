import { NgClass } from '@angular/common';
import { Component, computed, inject, linkedSignal, OnDestroy, OnInit, Signal, signal, WritableSignal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NgbAlert, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { Subscription, from, interval, map, of, switchMap } from 'rxjs';
import { AlertService } from '../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../Services/Authentication/authentication-service';
import { ConnectWalletService } from '../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { PriceFeedService } from '../../../Services/Blockchain/PriceFeed/price-feed-service';
import { ChannelPaymentRequestPayload, ChannelService, StreamerInfo, WatchNowPayLaterRequestPayload } from '../../../Services/Channel/channel-service';
import { UserService } from '../../../Services/User/user-service';
import { FormateDatePipe } from '../../Pipe/FormateDate.pipe';
import { NumberFormatPipe } from '../../Pipe/number-format.pipe';
import { Buyer, Content, ContentService, PurchasePageResponse } from '../../../Services/Content/content-service';
import { GetMoreMana } from '../../Modals/get-more-mana/get-more-mana';
import { ChannelServiceContract } from '../../../Services/Blockchain/SmartContracts/Channel/channel-service-contract';
import { environment } from '../../../../Environment/environment';
import { HttpParams, httpResource } from '@angular/common/http';
import { FundChannel } from '../../Modals/FundChannel/fund-channel/fund-channel';
import { RefundContent } from '../../Modals/RefundContent/refund-content/refund-content';
import { LoadingPageTransferService } from '../../LandingPage/Services/TransferService/loading-page-transfer-service';

@Component({
  selector: 'app-buy-component',
  imports: [NgClass, NumberFormatPipe, FormateDatePipe, RouterLink],
  templateUrl: './buy-component.html',
  styleUrl: './buy-component.css',
})
export class BuyComponent implements OnInit, OnDestroy {
  private contentService = inject(ContentService)
  private route = inject(ActivatedRoute);
  private router = inject(Router)
  private priceFeed = inject(PriceFeedService);
  private connectWalletService = inject(ConnectWalletService);
  private authService = inject(AuthenticationService);
  private modalService = inject(NgbModal);
  private channelService = inject(ChannelService);
  private alertService = inject(AlertService);
  private channelServiceContract = inject(ChannelServiceContract);
  private loadingPageTransferService = inject(LoadingPageTransferService)

  // Public variables (alphabetical)
  canExecute = true;
  channelPendingManaAmount = 0;
  connectedWallet?: string;
  countdown = 5;
  decentralandLogo = 'assets/decentraland-mana-logo.png';

  loading = signal(false);
  MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  maxNumberOfBuyers = this.contentService.maxNumberOfBuyers;

  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
  channel = toSignal(this.channelService.userChannels$, { requireSync: true });
  userChannelAWV = this.channelService.userChannelAWV;

  videoInfo: WritableSignal<Content>;
  contentBuyers: WritableSignal<Record<string, string>> = signal({});

  private OnPayLaterResource = httpResource<Boolean>(() => {
    if (!this.isLoggedIn()) {
      return undefined; 
    }

    if(this.channel().length == 0){
      return undefined
    }
    
    const params: Record<string, string> = {};
    params['contentId'] = this.route.snapshot.params['id'];

    return {
      url: environment.BackendURL + `Content/PayLater/Exist`, 
      params
    };
  });

  onPayLater = linkedSignal({
    source: () => ({
      loggedIn: this.isLoggedIn(),
      resourceVal: this.OnPayLaterResource.value()
    }),
    computation: (source) => {
      if (!source.loggedIn) {
        return false;
      }
      return source.resourceVal ?? false;
    }
  });

 private channelBalanceResource = rxResource({
    stream: () => {
      const channels = this.channel();
      const channelId = channels && channels.length > 0 ? channels[0].channelId : null;
      if (!channelId) return of(0);

      return from(this.channelServiceContract.callGetChannelBalance(channelId)).pipe(
        switchMap((balance) => {
          if (!balance) return of(0);

          return this.channelService.getChannelPendingManaAmount(channelId).pipe(
            map((manaAmount: number) => {
              this.channelPendingManaAmount = manaAmount;
              return balance - manaAmount;
            })
          );
        })
      );
    }
  });

  channelManabalance = linkedSignal({
    source: () => this.channelBalanceResource.value() ?? 0,
    computation: (netBalance) => {
      return netBalance;
    }
  });

  constructor() {
    this.connectedWallet = this.connectWalletService.getConnectedAccount();

    const videoInfo: Content = {
      contentId: '',
      creatorID: '',
      contentEnum: '',
      contentName: '',
      youtubeMainVideoID: '',
      youtubeProfilePicture: '',
      youtubeTrailerVideoID: '',
      youtubeUsername: '',
      contentType: '',
      createdDate: '',
      releaseDate: '',
      numbBidders: 0,
      startingCost: 0,
      hype: 0,
      description: '',
      thumbnail: '',
      isComplete: false,
      isViolator: false,
      duration: null,
      buyers: [],
      sentEmails: false,
      reportRate: 0,
      contentReports: [],
      activeDate: ''
    };

    this.videoInfo = signal(videoInfo)
  }

  ngOnInit(): void {
    const videoId: string = this.route.snapshot.params['id'];
    this.priceFeed.connect()

    this.contentService.fetchContent(videoId, false).subscribe((video: PurchasePageResponse) => {
      this.videoInfo.set(video.content);
      this.contentBuyers.set(video.buyerMapping)
    });
  }

  ngOnDestroy(): void {
    this.priceFeed.disconnect()
  }

  // Public functions (alphabetical)

  addSpaceBeforeUppercase(value: string): string {
    return value.replace(/([A-Z])/g, ' $1');
  }

  cancelPurchase() {
    const channelId = this.channel()[0].channelId;
    this.loading.set(true);
      const channelPaymentRequest: ChannelPaymentRequestPayload = {
        channelId: channelId,
        contentId: this.route.snapshot.params['id'],
      };
      this.channelService.refundChannelContent(channelPaymentRequest).subscribe({
        next: () => {
          this.loading.set(false);
          this.videoInfo.update(currentInfo => {
            const updatedBuyers = (currentInfo.buyers || []).filter(
              buyer => buyer.buyerId !== channelId
            );

            return {
              ...currentInfo,
              buyers: updatedBuyers
            };
          });
          this.alertService.addAlert("Cancellation Successful", 'success');
        },
        error: (error) => {
          this.loading.set(false);
          this.alertService.addAlert(error, 'danger');
        },
        complete: () => {}
      });
  }

  connectWallet() {
    this.connectWalletService.connectAccount().then(() => {
      this.connectedWallet = this.connectWalletService.getConnectedAccount();
    });
  }

  createChannel(event: Event): void {
    if (!this.isLoggedIn()) {
      this.alertService.addAlert('Logged in to create Channel.', "danger");
      event.preventDefault();
    } else {
      this.router.navigate(['/Create/Channel']);
    }
  }

  disconnectWallet() {
    this.connectWalletService.disconnectAccount().then(() => {
      this.connectedWallet = undefined;
    });
  }

  formatDuration(totalSeconds: number): string {
    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);

    if (hours > 0) {
      if (hours == 1) {
        if (minutes == 0) {
          return `${hours}hr`;
        } else if (minutes == 1) {
          return `${hours}hr ${minutes}min`;
        }
        return `${hours}hr ${minutes}mins`;
      }
      return `${hours}hrs ${minutes}mins`;
    }
    return `${minutes}mins`;
  }

  getCost(type: string): number {
    switch (type) {
      case 'Short Film':
        return this.contentService.shortFilmPrice;
      case 'Sports':
        return this.contentService.sportsPrice;
      case 'Concerts':
        return this.contentService.sportsPrice;
      case 'Movies':
        return this.contentService.moviePrice;
      default:
        return 0;
    }
  }

  getMoreMana() {
    this.modalService.open(GetMoreMana, { size: 'md', scrollable: true, centered: true, animation: false, })
  }

  getStatusClass(status: string) {
    switch (status) {
      case 'Active':
        return 'status-green';
      case 'InProgress':
        return 'status-purple';
      default:
        return 'status-grey';
    }
  }

  hasPurchased(): boolean {
    const channel = this.channel()[0];
    if (channel) {
      if (this.videoInfo().buyers.some(item => item.buyerId.includes(channel.channelId))) {
        return true;
      }
    }
    return false;
  }

  isActive(): boolean {
    return this.videoInfo().contentEnum === 'Active';
  }

  maxOwnersReached(): boolean {
    return this.videoInfo().buyers.length >= this.contentService.maxNumberOfBuyers;
  }

  navigateToYouTubeTrailer() {
    window.open('https://www.youtube.com/watch?v=' + this.videoInfo().youtubeTrailerVideoID, '_blank');
  }

  openCancelModal() {
    if (!this.canExecute) {
      this.alertService.addAlert(`You can Cancel in ${this.countdown} seconds`, "danger");
      return; // Function can't be executed yet
    }
    if (this.hasPurchased()) {
      const index = this.videoInfo().buyers.findIndex(item => item.buyerId.includes(this.channel()[0].channelId));
      if (index !== -1) {
        const refundManaAmount = this.videoInfo().buyers[index].manaAmount;
        const modalRef = this.modalService.open(RefundContent, { size: 'sm', scrollable: true, centered: true, animation: false });
        modalRef.componentInstance.refundManaAmount = refundManaAmount;
        modalRef.result.then(result => {
          if (result === "refund content") {
            if (this.channel()) {
              this.cancelPurchase();
              this.startCountdown();
            } else {
              this.alertService.addAlert("Channel Not Connected", "danger");
            }
          }
        });
      } else {
        this.alertService.addAlert("Refund Amount Not Found", "danger");
      }
    }
  }

  openFundChannelModal() {
    if (this.channel()) {
      const modelRef = this.modalService.open(FundChannel, { size: 'sm', scrollable: true, centered: true, animation: false });
      modelRef.componentInstance.channelId = this.channel()[0].channelId
      modelRef.componentInstance.channelName = this.channel()[0].channelName
      modelRef.result.then(result => {
        if (result === "connecting Wallet") {
          this.connectWalletService.connectAccount().then(() => {
            if (this.channel()) {
              const modelRef = this.modalService.open(FundChannel, { size: 'sm', scrollable: true, centered: true, animation: false });
              modelRef.componentInstance.channelId = this.channel()[0].channelId
              modelRef.componentInstance.channelName = this.channel()[0].channelName
              modelRef.result.then(result => {
                if (result === "fund successful") {
                  this.alertService.addAlert("Channel Successfully Funded", 'success');
                } else if (result === "fund failed") {
                  this.alertService.addAlert("Failed to Fund Channel", "danger");
                } else if (result === "connecting Wallet") {
                  this.openFundChannelModal();
                }
              });
            }
          });
        } else {
          if (result === "fund successful") {
            this.alertService.addAlert("Channel Successfully Funded", 'success');
          } else if (result === "fund failed") {
            this.alertService.addAlert("Failed to Fund Channel", "danger");
          }
        }
      });
    }
  }

  openWatchNowPayLaterModal() {
    if (!this.canExecute) {
      this.alertService.addAlert(`You can Purchase in ${this.countdown} seconds`, "danger");
      return; // Function can't be executed yet
    }
    const watchNowPayLaterRequestPayload: WatchNowPayLaterRequestPayload = {
      channelId: this.channel()[0].channelId,
      contentId: this.route.snapshot.params['id'],
      paymentIncrements: 4
    };
    if ((this.channelManabalance() * (this.MANA_PRICE() ?? 0)) < (this.getCost(this.videoInfo().contentType) * this.userChannelAWV() / watchNowPayLaterRequestPayload.paymentIncrements)) {
      this.alertService.addAlert(`Insufficent Funds`, "danger");
      return; 
    }

    this.loading.set(true);
    this.channelService.watchNowPayLater(watchNowPayLaterRequestPayload).subscribe({
      next: (manaAmount) => {
        const newBuyer: Buyer = {
          buyerId: this.channel()[0].channelId,
          manaAmount: Number(manaAmount)
        };
        this.videoInfo.update(currentInfo => {
          const updatedBuyers = [...(currentInfo.buyers || []), newBuyer].sort(
            (a, b) => b.manaAmount - a.manaAmount
          );

          return {
            ...currentInfo,
            buyers: updatedBuyers
          };
        });
        this.loading.set(false);
        this.alertService.addAlert('Purchase Successful', 'success');
        const cost = this.userChannelAWV() * this.getCost(this.videoInfo().contentType);
        this.channelManabalance.set(this.channelManabalance() - (cost / watchNowPayLaterRequestPayload.paymentIncrements) * (this.MANA_PRICE() ?? 0));
      },
      error: (error) => {
        this.loading.set(false);
        this.alertService.addAlert(error, 'danger');
        this.channelManabalance.set(0);
      },
      complete: () => {}
    });

  }

  payLater() {
      if (this.onPayLater()) {
        this.contentService.removeFromPayLater(this.route.snapshot.params['id']).subscribe({
          next: () => {},
          error: (error) => {
            this.alertService.addAlert(error, 'danger');
          },
          complete: () => {
            this.alertService.addAlert("Removed From Pay Later", 'success');
            this.contentService.decrementPayLater()
            this.onPayLater.set(false);;
          }
        });
      } else {
        this.contentService.addToPayLater(this.route.snapshot.params['id']).subscribe({
          next: () => {

          },
          error: (error) => {
            this.alertService.addAlert(error, 'danger');
          },
          complete: () => {
            this.alertService.addAlert("Added To Pay Later", 'success');
            this.contentService.incrementPayLater()
            this.onPayLater.set(true);
          }
        });
      }
  }

  purchase() {
    const channelId = this.channel()[0].channelId;
    if (!this.canExecute) {
      this.alertService.addAlert(`You can Purchase in ${this.countdown} seconds`, "danger");
      return; // Function can't be executed yet
    }
    if ((this.channelManabalance() * (this.MANA_PRICE() ?? 0)) < (this.getCost(this.videoInfo().contentType) * this.userChannelAWV())) {
      this.alertService.addAlert(`Insufficent Funds`, "danger");
      return; // Function can't be executed yet
    }
    this.loading.set(true);
    const channelPaymentRequest: ChannelPaymentRequestPayload = {
      channelId: channelId,
      contentId: this.route.snapshot.params['id'],
    };
    this.channelService.payForContent(channelPaymentRequest).subscribe({
      next: (manaAmount) => {
        const newBuyer: Buyer = {
          buyerId: this.channel()[0].channelId,
          manaAmount: Number(manaAmount)
        };
        this.videoInfo.update(currentInfo => {
          const updatedBuyers = [...(currentInfo.buyers || []), newBuyer].sort(
            (a, b) => b.manaAmount - a.manaAmount
          );

          return {
            ...currentInfo,
            buyers: updatedBuyers
          };
        });
        this.loading.set(false);
        this.alertService.addAlert('Purchase Successful', 'success');
        const cost = this.userChannelAWV() * this.getCost(this.videoInfo().contentType);
        this.channelManabalance.set(this.channelManabalance() - cost * (this.MANA_PRICE() ?? 0));
      },
      error: (error) => {
        this.loading.set(false);
        this.alertService.addAlert(error, 'danger');
        this.channelManabalance.set(0);
      },
      complete: () => {}
    });

  }

  startCountdown() {
    this.canExecute = false;
    this.countdown = 5;
    this.updateCountdown();
  }

  updateCountdown() {
    if (this.countdown > 0) {
      setTimeout(() => {
        this.countdown--;
        this.updateCountdown();
      }, 1000);
    } else {
      this.canExecute = true;
    }
  }


}

