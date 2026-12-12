import { Component, inject, OnDestroy, OnInit, signal, WritableSignal } from '@angular/core';
import { config } from '../../../../Services/Blockchain/Config/config';
import { toSignal } from '@angular/core/rxjs-interop';
import { watchConnection } from '@wagmi/core';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { ConnectWalletService } from '../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { PriceFeedService } from '../../../../Services/Blockchain/PriceFeed/price-feed-service';
import { UserService } from '../../../../Services/User/user-service';
import { PayToRankUpService } from '../../../../Services/Blockchain/SmartContracts/PayToRankUp/pay-to-rank-up-service';

@Component({
  selector: 'app-pay-to-rank-up-component',
  imports: [],
  templateUrl: './pay-to-rank-up-component.html',
  styleUrl: './pay-to-rank-up-component.css',
})
export class PayToRankUpComponent implements OnInit, OnDestroy{

    private connectWalletService = inject(ConnectWalletService);
    private authService = inject(AuthenticationService); 
    private userService = inject(UserService);
    private priceFeed = inject(PriceFeedService);
    public alertService = inject(AlertService);
    private payToRankUpService = inject(PayToRankUpService);

  decentralandLogo = 'assets/decentraland-mana-logo.png'
  MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  connectedWallet: WritableSignal<string | undefined> = signal(undefined);
  accountbalance = 0
  loading = signal(false);

  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
  User = toSignal(this.userService.userProfile$, { requireSync: true });  

  

  constructor(){
      this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
      if(this.connectedWallet()){
        this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
          this.accountbalance = balance
        })
      }
      else{
        if(localStorage.getItem("@appkit/connection_status") == "connected"){
          const cache = localStorage.getItem("@appkit/ens_cache");
          if (cache) {
            const parsed = JSON.parse(cache);
            const addressKey = Object.keys(parsed)[0];
            const address:string = parsed[addressKey]?.address;
            this.connectedWallet.set(address)
            if(address){
              this.connectWalletService.accountManaBalance(address).then(balance =>{
                this.accountbalance = balance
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
              this.accountbalance = balance
            })
          }else{
            this.connectedWallet.set(undefined)
          }
        },
      });
  }

  ngOnInit(): void {
    this.priceFeed.connect();
  }

  ngOnDestroy(): void {
    this.priceFeed.disconnect();
  }

  connectWallet(){
    if(this.isLoggedIn()){
      this.connectWalletService.connectAccount().then(() => {
        this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
        if(this.connectedWallet()){
          this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
            this.accountbalance = balance
          })
        }
      });
    }
    else{
      this.alertService.addAlert("Login before you connect your wallet.", "danger")
    }
  }


  archonPass(){
    if(!this.isLoggedIn()){
      this.alertService.addAlert('Must be logged in.', 'danger')
      return
    }
    const manaPrice = this.MANA_PRICE();
    if(manaPrice == null || manaPrice == 0){
      this.alertService.addAlert("Unable to get accurate mana price","danger")
      return;
    }
    const connectedWallet = this.connectWalletService.getConnectedAccount();
    if(connectedWallet){
      const manaNeeded = 250000 / (manaPrice);
      this.connectWalletService.accountManaBalance(connectedWallet).then(accountBalance => {
        if(manaNeeded > accountBalance){
          this.alertService.addAlert("You do not have enough MANA","danger")
          return;
        }
          this.payToRankUpService.callArchonPass(this.User().userId, manaPrice!).then(success => {
            if(success){
              this.userService.setArchonPassTrue()
                  this.alertService.addAlert('Archon Pass Transaction Successful', 'success')
                  if(this.connectedWallet()){
                    this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
                      this.accountbalance = balance
                    })
                  }
                } else{
                  this.alertService.addAlert('Failed Transaction', 'danger')
                }
              })
            })
          }
      else{
        this.alertService.addAlert("Connect crypto wallet","danger")
        this.connectedWallet.set(undefined)
      }
    }

    masterPass(){
    if(!this.isLoggedIn()){
      this.alertService.addAlert('Must be logged in.', 'danger')
      return
    }
    const manaPrice = this.MANA_PRICE();
    if(manaPrice == null || manaPrice == 0){
      this.alertService.addAlert("Unable to get accurate mana price","danger")
      return;
    }
    const connectedWallet = this.connectWalletService.getConnectedAccount();
    if(connectedWallet){
      const manaNeeded = 250000 / (manaPrice);
      this.connectWalletService.accountManaBalance(connectedWallet).then(accountBalance => {
        if(manaNeeded > accountBalance){
          this.alertService.addAlert("You do not have enough MANA","danger")
          return;
        }
          this.payToRankUpService.callMasterPass(this.User().userId, manaPrice!).then(transactionHash => {
            if(transactionHash){
              this.userService.setMasterPassTrue()
                  this.alertService.addAlert('Master Pass Transaction Successful', 'success')
                  if(this.connectedWallet()){
                    this.connectWalletService.accountManaBalance(this.connectedWallet()!).then(balance =>{
                      this.accountbalance = balance
                    })
                  }
                } else{
                  this.alertService.addAlert('Failed Transaction', 'danger')
                }
              })
            })
          }
      else{
        this.alertService.addAlert("Connect crypto wallet","danger")
        this.connectedWallet.set(undefined)
      }
    }
}


