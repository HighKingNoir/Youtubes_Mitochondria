import { Component, computed, inject, linkedSignal, OnDestroy, OnInit, Signal, signal, WritableSignal } from '@angular/core';
import { Buyer, Content, ContentService, PurchasePageResponse } from '../../../Services/Content/content-service';
import { NgClass } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { toSignal } from '@angular/core/rxjs-interop';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { ActivatedRoute, isActive, RouterLink } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { watchConnection } from '@wagmi/core';
import { max } from 'rxjs';
import { parseUnits } from 'viem';
import { environment } from '../../../../Environment/environment';
import { isNumber } from '../../../Directives/Validators/isNumber';
import { AlertService } from '../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../Services/Authentication/authentication-service';
import { ConnectWalletService } from '../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { PriceFeedService } from '../../../Services/Blockchain/PriceFeed/price-feed-service';

import { GetMoreMana } from '../../Modals/get-more-mana/get-more-mana';
import { DecimalRoundPipe } from '../../Pipe/decimal-round.pipe';
import { FormateDatePipe } from '../../Pipe/FormateDate.pipe';
import { NumberFormatPipe } from '../../Pipe/number-format.pipe';
import { AuctionService } from '../../../Services/Blockchain/SmartContracts/Auction/auction-service';
import { UserService } from '../../../Services/User/user-service';
import { config } from '../../../Services/Blockchain/Config/config';
import { LoadingPageTransferService } from '../../LandingPage/Services/TransferService/loading-page-transfer-service';

@Component({
  selector: 'app-auction-component',
  imports: [NgClass, NumberFormatPipe, FormateDatePipe, ReactiveFormsModule, DecimalRoundPipe, RouterLink],
  templateUrl: './auction-component.html',
  styleUrl: './auction-component.css',
})
export class AuctionComponent implements OnInit, OnDestroy{
  private contentService = inject(ContentService)
  private route = inject(ActivatedRoute);
  private priceFeed = inject(PriceFeedService);
  private connectWalletService = inject(ConnectWalletService);
  private authService = inject(AuthenticationService);
  private modalService = inject(NgbModal);
  private alertService = inject(AlertService);
  private auctionService = inject(AuctionService);
  private userService = inject(UserService);
  private loadingPageTransferService = inject(LoadingPageTransferService)

  MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  accountbalance = signal(0);
  connectedWallet: WritableSignal<string | undefined> = signal(undefined);
  decentralandLogo = 'assets/decentraland-mana-logo.png';

  loading = signal(false);;
  manaForm: FormGroup;
  videoInfo: WritableSignal<Content>;
  contentBuyers: WritableSignal<Record<string, string>> = signal({});

  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
  User = toSignal(this.userService.userProfile$, { requireSync: true });  

  hasPaid: Signal<boolean> = computed(() => {
    const user = this.User();
    if (user) {
      if (this.videoInfo().buyers.some(item => item.buyerId.includes(user.userId))) {
        return true;
      }
    }
    return false;
  });

  constructor(){
    this.manaForm = new FormGroup({
      dollarAmount : new FormControl('',[Validators.required, isNumber]),
    })
    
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
    
      this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
      if(this.connectedWallet()){
        this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
          this.accountbalance.set(balance)
        })
      }
      else{
        if(localStorage.getItem("@appkit/connection_status") == "connected"){
          const cache = localStorage.getItem("@appkit/ens_cache");
          if (cache) {
            const parsed = JSON.parse(cache);
            const addressKey = Object.keys(parsed)[0];
            const address = parsed[addressKey]?.address;
            this.connectedWallet.set(address)
            if(this.connectedWallet()){
              this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
                this.accountbalance.set(balance)
              })
            }
          }     
        }
      }

      watchConnection(config, {
        onChange: (account) => { 
          const address = account.address;
          if (address) {
            this.connectedWallet.set(address)
            this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
              this.accountbalance.set(balance)
            })
          }else{
            this.connectedWallet.set(undefined)
          }
        },
      });

  }

  private OnPayLaterResource = httpResource<Boolean>(() => {
    if (!this.isLoggedIn()) {
      return undefined; 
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

  ngOnInit(): void {
    const videoId: string = this.route.snapshot.params['id'];
    this.priceFeed.connect()
    this.contentService.fetchContent(videoId, true).subscribe((video: PurchasePageResponse) => {
      this.videoInfo.set(video.content);
      this.contentBuyers.set(video.buyerMapping)
    });
  }

  ngOnDestroy(): void {
    this.priceFeed.disconnect();
  }

  bid(){
    if(this.manaForm.get('dollarAmount')?.value < this.videoInfo().startingCost){
      this.alertService.addAlert(`Must be atleast $${this.videoInfo().startingCost} to place bid`, 'danger')
      return
    }
    const connectedWallet = this.connectWalletService.getConnectedAccount();
    if(connectedWallet){
      const mana = (this.manaForm.get('dollarAmount')?.value / (this.MANA_PRICE() ?? 0)).toString();
      this.auctionService.callPlaceBid(this.videoInfo().contentId, this.User().userId, mana).then(success => {
        if(success){
          const newBuyer: Buyer = {
            buyerId: this.User().username,
            manaAmount: Number(mana)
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
          this.alertService.addAlert('Bid Successful', 'success')
          if(this.connectedWallet()){
            this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
              this.accountbalance.set(balance)
            })
          }
        }
      });
    }
    else{
      this.connectedWallet.set(undefined)
    }
  }

  raiseBid(){
    if(this.manaForm.get('dollarAmount')?.value < 5){
      this.alertService.addAlert("Must be atleast $5 to raise bid", 'danger')
      return
    }
    const connectedWallet = this.connectWalletService.getConnectedAccount();
    if(connectedWallet){
      const mana = (this.manaForm.get('dollarAmount')?.value / (this.MANA_PRICE() ?? 0)).toString();
      if(this.accountbalance() * (this.MANA_PRICE() ?? 0) < Number(mana) * (this.MANA_PRICE() ?? 0)){
        this.alertService.addAlert("Amount Entered Exceeds Your Mana balance", "danger")
        return
      }
      this.auctionService.callRaiseBid(this.videoInfo().contentId, this.User().userId, mana).then(success => {
        if(success){
          const index = this.videoInfo().buyers.findIndex(item => item.buyerId.includes(this.User().userId));
          if (index !== -1) {
            this.videoInfo().buyers[index].manaAmount = this.videoInfo().buyers[index].manaAmount + Number(mana);
          }
          this.alertService.addAlert('Bid Increase Successful', 'success')
          if(this.connectedWallet()){
            this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
              this.accountbalance.set(balance)
            })
          }
        } 
      })
    }
    else{
      this.connectedWallet.set(undefined)
    }
  }

  cancelBid(){
    if(this.connectWalletService.isConnected()){
      this.auctionService.callCancelBid(this.videoInfo().contentId, this.User().userId).then(transactionHash => {
        if(transactionHash){
          this.videoInfo.update(currentInfo => {
            const updatedBuyers = (currentInfo.buyers || []).filter(
              buyer => buyer.buyerId !== this.User().userId
            );

            return {
              ...currentInfo,
              buyers: updatedBuyers
            };
          });
          this.alertService.addAlert('Bid Cancellation Successful', 'success')
          if(this.connectedWallet()){
            this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
              this.accountbalance.set(balance)
            })
          }
        }
        else{
          this.alertService.addAlert('Failed Transaction', 'danger')
        }
      });
    }
    else{
      this.connectedWallet.set(undefined)
    }
    
  }

  async gaslessPlaceBid(){
    if(!this.connectWalletService.isConnected()){
      return;
      
    }
    if(this.manaForm.get('dollarAmount')?.value < this.videoInfo().startingCost){
      this.alertService.addAlert(`Must be atleast $${this.videoInfo().startingCost} to place bid`, 'danger')
      return
    }
    const contentId = this.videoInfo().contentId
    const dollarAmount = this.manaForm.get('dollarAmount')?.value;
    const manaAmount = parseUnits((dollarAmount / (this.MANA_PRICE() ?? 0)).toString(), 18);
    // this.auctionService.callGaslessPlaceBid(contentId, this.User().userId, manaAmount.toString()).then(returnStatus => {
    //   if(returnStatus){
    //     this.alertService.addAlert('Gasless Bid Successful', 'success')
    //   }
    // })
  }
  
    async gaslessRaiseBid(){
      if(!this.connectWalletService.isConnected()){
        return;
      }
      if(this.manaForm.get('dollarAmount')?.value < 5){
        this.alertService.addAlert("Must be atleast $5 to raise bid", 'danger')
        return
      }
      const contentId = this.videoInfo().contentId
      const dollarAmount = this.manaForm.get('dollarAmount')?.value;
      const manaAmount = parseUnits((dollarAmount / (this.MANA_PRICE() ?? 0)).toString(), 18);
      // this.auctionService.callGaslessRaiseBid(contentId, this.User().userId, manaAmount.toString()).then(returnStatus => {
      //   if(returnStatus){
      //     this.alertService.addAlert('Gasless Bid Increase Successful', 'success')
      //   }
      // })
    }
  
    async gaslessCancelBid(){
      if(!this.connectWalletService.isConnected()){
        return;
      }

      const contentId = this.videoInfo().contentId
      // this.auctionService.callGaslessCancelBid(contentId, this.User().userId).then(returnStatus => {
      //   if(returnStatus){
      //     this.alertService.addAlert('Gasless Bid Cancellation Successful', 'success')
      //   }
      // })
    }

  navigateToYouTubeTrailer() {
    window.open('https://www.youtube.com/watch?v=' + this.videoInfo().youtubeTrailerVideoID, '_blank'); 
  }

  isActive(): boolean{
    return this.videoInfo().contentEnum === 'Active'
  }

  connectWallet(){
    if(this.isLoggedIn()){
      this.connectWalletService.connectAccount().then(() => {
        this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
        if(this.connectedWallet()){
          this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
            this.accountbalance.set(balance)
          })
        }
      });
    }
    else{
      this.alertService.addAlert("Login before you connect your wallet.", "danger")
    }
  }
  

  disconnectWallet(){
    this.connectWalletService.disconnectAccount().then(() => {
      this.connectedWallet.set(undefined)
    })
  }

  

  getMoreMana() {
    this.modalService.open(GetMoreMana, { size: 'md', scrollable: true, centered: true, animation: false, })
  }

  max(){
    this.manaForm.get('dollarAmount')?.setValue((this.accountbalance() * (this.MANA_PRICE() ?? 0)).toFixed(2))
  }

  addSpaceBeforeUppercase(value: string): string {
    return value.replace(/([A-Z])/g, ' $1');
  }

  getStatusClass(status: string) {
    switch (status) {
      case 'Active':
        return 'status-green';
      case 'InProgress':
        return 'status-purple'
      default:
        return 'status-grey';
    }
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
  
  formatDuration(totalSeconds: number): string {
    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);

    if(hours > 0){
      if(hours == 1){
        if(minutes == 0){
          return `${hours}hr`;
        }
        else if(minutes == 1){
          return `${hours}hr ${minutes}min`;
        }   
        return `${hours}hr ${minutes}mins`;
      }
      return `${hours}hrs ${minutes}mins`;
    }
    return `${minutes}mins`;
    
  }
 }
