import { DecimalPipe } from '@angular/common';
import { Component, effect, inject, linkedSignal, OnDestroy, OnInit, signal, WritableSignal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { watchConnection } from '@wagmi/core';
import { interval } from 'rxjs';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../../Services/Authentication/authentication-service';
import { ConnectWalletService } from '../../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { UserService } from '../../../../../Services/User/user-service';
import { AddressShortenerPipe } from '../../../../Pipe/address-shortener.pipe';
import { config } from '../../../../../Services/Blockchain/Config/config';
import { PriceFeedService } from '../../../../../Services/Blockchain/PriceFeed/price-feed-service';
import { WarchestService } from '../../../../../Services/Blockchain/SmartContracts/Warchest/warchest-service';

@Component({
  selector: 'app-warchest-withdrawal',
  imports: [ReactiveFormsModule, AddressShortenerPipe, DecimalPipe],
  templateUrl: './warchest-withdrawal.html',
  styleUrl: './warchest-withdrawal.css',
})
export class WarchestWithdrawal implements OnDestroy {
  private priceFeed = inject(PriceFeedService);
  private connectWalletService = inject(ConnectWalletService)
  public activeModal = inject(NgbActiveModal);
  private warchestService = inject(WarchestService);
  private userService = inject(UserService);
  private alertService = inject(AlertService);
  private fb = inject(FormBuilder);

  userbalance = signal<number>(0);
  connectedWallet: WritableSignal<string | undefined> = signal(undefined);
  MANA_PRICE = toSignal(this.priceFeed.getPrice(), { initialValue: 0 });
  dollarForm: FormGroup

  User = toSignal(this.userService.userProfile$, { requireSync: true });

  userResource = linkedSignal({
    source: () => ({
      user: this.User(),
    }),
    computation: (source): number => {
      if (source.user.contentCreator) {
        this.warchestService.callGetUserBalance(this.User().userId).then(balance => {
          if (balance !== null && balance !== undefined) {
              this.userbalance.set(balance)
              return 0;
          }
          else {
            this.alertService.addAlert("Failed to get balance.", 'danger')
            return 0;
          }
        });
      }

      return 0;
    }
  });

  constructor() {
    this.priceFeed.connect()
    effect(() => {
      const user = this.User();
      if (user?.contentCreator && user.userId) {
        this.warchestService.callGetUserBalance(user.userId).then(balance => {
          if (balance !== null && balance !== undefined) {
            this.userbalance.set(balance);
          } else {
            this.alertService.addAlert("Failed to get balance.", 'danger');
          }
        });
      }
    });

    this.dollarForm = this.fb.group({
      dollarAmount: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/)]]
    });
    this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
    const connectionStatus = localStorage.getItem("@appkit/connection_status")
    if (connectionStatus == "disconnected") {
      this.connectedWallet.set(undefined)
    }
    watchConnection(config, {
      onChange: (account) => {
        const address = account.address;
        if (address) {
          this.connectedWallet.set(address)
        } else {
          this.connectedWallet.set(undefined)
        }
      },
    });

  }


  ngOnDestroy(): void {
    this.priceFeed.disconnect();
  }

  switchWallet(): void {
    this.connectWalletService.disconnectAccount().then(() => {
      this.connectedWallet.set(undefined)
    })
  }


  getManaAmount(): number {
    const price = this.MANA_PRICE();

    if (!price || price <= 0) {
      this.alertService.addAlert("Mana Price is zero.", 'danger')
      throw new Error("Mana Price is zero.");
    }

    return this.totalWithdrawn / price;
  }

  get totalWithdrawn(): number {
    const dollarAmount = this.dollarForm.get('dollarAmount')?.value;
    return dollarAmount ? dollarAmount / 0.9 : 0;
  }

  withdrawFunds() {
    const manaPrice = this.MANA_PRICE() ?? 0;
    if (this.connectedWallet()) {
      if (this.userbalance() * manaPrice < this.totalWithdrawn) {
        this.alertService.addAlert("Amount entered exceeds your balance.", 'danger')
        return
      }
      if (this.User().rank == 1) {
        this.alertService.addAlert("Must Be Reach Rank 2", 'danger')
        return
      }
      if (this.connectedWallet()!.toLowerCase() !== this.User().personalWallet!.toLowerCase()) {
        this.alertService.addAlert("Connect to the Crypto Address " + this.User().personalWallet + " To Withdraw", 'danger')
        return
      }
      if (this.dollarForm.valid) {
        this.warchestService.callUserWithdraw(this.User().userId, this.getManaAmount()).then(transactionHash => {
          if (transactionHash) {
            this.alertService.addAlert('Withdraw Successful', 'success')
            this.warchestService.callGetUserBalance(this.User().userId).then(balance => {
            if (balance !== null && balance !== undefined) {
                this.userbalance.set(balance);
            }
            else {
              this.alertService.addAlert("Failed to get balance.", 'danger')
            }
          });
          }
          else {
            this.alertService.addAlert('Failed Transaction', 'danger')
          }
        });
      }
      else {
        this.alertService.addAlert('Please enter a valid dollar amount (e.g., 10.00)', 'danger')
      }
    }
    else {
      this.connectedWallet.set(undefined)
    }

  }
}
