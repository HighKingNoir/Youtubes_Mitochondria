import { Component, inject, signal } from '@angular/core';
import { GoogleAPIService, UserInfo } from '../../../Services/GoogleApi/google-apiservice';
import { ActivatedRoute, RouterLink, RouterLinkActive } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../Services/Alert/alert-service';
import { UserService } from '../../../Services/User/user-service';
import { LimitedUsePolicy } from '../../Modals/limited-use-policy/limited-use-policy';
import { Rank } from '../../Modals/Rank/rank/rank';
import { toSignal } from '@angular/core/rxjs-interop';
import { PersonalWallet } from '../../Modals/PersonalWallet/personal-wallet/personal-wallet';
import { ConnectWalletService } from '../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { WarchestWithdrawal } from '../Modals/WarchestWithdrawal/warchest-withdrawal/warchest-withdrawal';
import { ImportYoutubeVideo } from '../Modals/ImportYoutubeVideo/import-youtube-video/import-youtube-video';

@Component({
  selector: 'app-content-page-sidebar',
  imports: [RouterLinkActive, RouterLink],
  templateUrl: './content-page-sidebar.html',
  styleUrl: './content-page-sidebar.css',
})
export class ContentPageSidebar {
  UserInfo = signal<UserInfo | undefined>(undefined);
  YoutubeLogo = "assets/YoutubeLogo.png";
  year: number = new Date().getFullYear();

  private alertService = inject(AlertService);
  private connectWalletService = inject(ConnectWalletService);
  private googleAPIService = inject(GoogleAPIService);
  private modalService = inject(NgbModal);
  private route = inject(ActivatedRoute);
  private userService =  inject(UserService);

  User = toSignal(this.userService.userProfile$, { requireSync: true });

  constructor() {
    const fragment = this.route.snapshot.fragment;
    if (fragment) {
      this.googleAPIService.loadYoutubeAccount();
    } else if (this.isLoggedIn()) {
      this.googleAPIService.loadYoutubeAccount();
    }

    this.googleAPIService.userProfileSubject.subscribe(user => {
      if (user) {
        this.UserInfo.set(user);
      }
    });
  }

  // Public Functions (Alphabetical)
  getYoutubeAccount() {
    this.googleAPIService.getYoutubeAccount();
  }

  isLoggedIn(): boolean {
    return this.googleAPIService.isLoggedIn();
  }

  openContentTeir() {
    this.modalService.open(Rank, { size: 'lg', scrollable: true, centered: true, animation: false });
  }

  openCreate() {
    if (this.User().personalWallet === null) {
      this.modalService.open(PersonalWallet, { size: 'md', scrollable: true, centered: true, animation: false }).result.then((result) => {
        if (result === "connecting Wallet") {
          this.connectWalletService.connectAccount().then(() => {
            const isConnected = this.connectWalletService.isConnected();
            if (isConnected) {
              this.modalService.open(PersonalWallet, { size: 'md', scrollable: true, centered: true, animation: false }).result.then(result => {
                if (result === "personal wallet connected") {
                  this.alertService.addAlert("Wallet Successfully Set", 'success');
                  this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true, keyboard: false, backdrop: 'static', animation: false });
                } else if (result === "Use Another Wallet") {
                  this.openCreate();
                } else {
                  this.alertService.addAlert(result, "danger");
                }
              });
            } else {
              this.openCreate();
            }
          });
        } else {
          if (result === "personal wallet connected") {
            this.alertService.addAlert("Wallet Successfully Set", 'success');
            this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true, keyboard: false, backdrop: 'static', animation: false });
          } else if (result === "Use Another Wallet") {
            this.openCreate();
          } else {
            this.alertService.addAlert(result, "danger");
          }
        }
      });
    } else {
      this.modalService.open(ImportYoutubeVideo, { size: 'lg', scrollable: true, centered: true, keyboard: false, backdrop: 'static', animation: false });
    }
  }

  openLimitedUsePolicy() {
    this.modalService.open(LimitedUsePolicy, { size: 'sm', scrollable: true, centered: true, animation: false });
  }

  openWarChestModal() {
    this.modalService.open(WarchestWithdrawal, { size: 'sm', scrollable: true, centered: true, animation: false }).result.then(result => {
      if (result === "connecting Wallet") {
        this.connectWalletService.connectAccount().then(() => {
          const isConnected = this.connectWalletService.isConnected();
          if (isConnected) {
            this.modalService.open(WarchestWithdrawal, { size: 'sm', scrollable: true, centered: true, animation: false });
          } else {
            this.openWarChestModal();
          }
        });
      } else if (result === "switch Wallet") {
        this.openWarChestModal();
      }
    });
  }
}

