import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal, WritableSignal } from '@angular/core';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService, AuthenticationResponse } from '../../../../Services/Authentication/authentication-service';
import { UserService, PersonalWalletPayload } from '../../../../Services/User/user-service';
import { AddressShortenerPipe } from '../../../Pipe/address-shortener.pipe';
import { TwoFactorAuthentication } from '../../TwoFactorAuthentication/two-factor-authentication/two-factor-authentication';
import { ConnectWalletService } from '../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { watchConnection } from '@wagmi/core';
import { config } from '../../../../Services/Blockchain/Config/config';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
  selector: 'app-personal-wallet',
  imports: [AddressShortenerPipe],
  templateUrl: './personal-wallet.html',
  styleUrl: './personal-wallet.css',
})
export class PersonalWallet  {
  public activeModal = inject(NgbActiveModal);
  private connectWalletService = inject(ConnectWalletService);
  private userService = inject(UserService);
  private alertService = inject(AlertService);
  private modalService = inject(NgbModal);


  connectedWallet: WritableSignal<string | undefined> = signal(undefined);
  User = toSignal(this.userService.userProfile$, { requireSync: true });


  readonly nextWalletChange = computed(() => {
    const nextTimeStr = this.User()?.nextWalletChangeTime;
    if (!nextTimeStr) return undefined;

    const nextTime = new Date(nextTimeStr).getTime();
    const now = Date.now();

    if (nextTime > now) {
      const formattedDate = new Date(nextTimeStr).toLocaleString();
      return `Next change available: ${formattedDate}`;
    }

    return undefined;
  });

  constructor() {
    this.connectedWallet.set(this.connectWalletService.getConnectedAccount())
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


  back() {
    this.activeModal.close('Close click');
  }

  disconnect() {
    this.connectWalletService.disconnectAccount().then(() => {
      this.connectedWallet.set(undefined)
    })
  }

  connect() {
    if (this.connectedWallet()) {
      const personalWalletPayload: PersonalWalletPayload = {
        personalWallet: this.connectedWallet()!,
        code: ''
      }
      this.userService.setUserPersonalWallet(personalWalletPayload).subscribe({
        next: (data: AuthenticationResponse) => {
          if (data.mfaEnabled) {
            const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false, })
            modalRef.componentInstance.personalWalletPayload = personalWalletPayload;
            modalRef.result.then(result => {
              if (result === "success") {
                this.userService.setPersonalWallet(personalWalletPayload.personalWallet)
                this.activeModal.close('personal wallet connected')
              }
            })
          } else {
            this.userService.setPersonalWallet(personalWalletPayload.personalWallet)
            this.activeModal.close('personal wallet connected')
          }
        },
        error: (error) => {
          this.alertService.addAlert(error, "danger")
          this.activeModal.close(error)
        },
        complete: () => {
        }
      })
    }

  }
}
