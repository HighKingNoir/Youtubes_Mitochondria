import { Component, computed, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { PasswordChangePayload, UsernameChangePayload, UserService } from '../../../../Services/User/user-service';
import { AddressShortenerPipe } from '../../../Pipe/address-shortener.pipe';
import { AbstractControl, FormControl, FormGroup, NonNullableFormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationResponse, AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { TwoFactorAuthentication } from '../../../Modals/TwoFactorAuthentication/two-factor-authentication/two-factor-authentication';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { ChangeEmail } from '../../Modals/ChangeEmail/change-email/change-email';
import { Confirmation } from '../../../Modals/Confirmation/confirmation/confirmation';
import { Router } from '@angular/router';
import { NgClass } from '@angular/common';
import { PersonalWallet } from '../../../Modals/PersonalWallet/personal-wallet/personal-wallet';
import { ConnectWalletService } from '../../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';

@Component({
  selector: 'app-settings-component',
  imports: [AddressShortenerPipe, ReactiveFormsModule, NgClass],
  templateUrl: './settings-component.html',
  styleUrl: './settings-component.css',
})
export class SettingsComponent {
  private userService = inject(UserService)
  private alertService = inject(AlertService);
  private authService = inject(AuthenticationService)
  private fb = inject(NonNullableFormBuilder);
  private modalService = inject(NgbModal);
  private router = inject(Router)
  private connectWalletService = inject(ConnectWalletService);

  readonly showCurrentPassword = signal(false);
  readonly showNewPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  User = toSignal(this.userService.userProfile$, { requireSync: true });
  readonly username = computed(() => this.User()?.username);

  usernameForm = new FormGroup({
    username: new FormControl('', 
      [Validators.required, Validators.pattern('^[a-zA-Z0-9_-]{3,15}$')], 
      [this.authService.validateUsernameAvailability()]
    ),
  });

  
  constructor(){
    effect(() => {
      const currentUsername = this.username();
      if (currentUsername && currentUsername !== "") {
        this.usernameForm.get('username')?.setValue(currentUsername, { emitEvent: false });
      }
    });
  }

  readonly passwordForm = this.fb.group({
    currentPassword: ['', Validators.required],
    newPassword: ['', Validators.required],
    confirmNewPassword: ['', Validators.required]
  }, { validators: [this.passwordMatchValidator] });


  private readonly passwordControlEvents = toSignal(this.passwordForm.events);

  readonly currentPasswordHasError = computed(() => {
    this.passwordControlEvents();
    const ctrl = this.passwordForm.controls.currentPassword;
    return ctrl.invalid && ctrl.touched && ctrl.value !== '';
  });

  readonly newPasswordHasError = computed(() => {
    this.passwordControlEvents();
    const ctrl = this.passwordForm.controls.newPassword;
    return ctrl.invalid && ctrl.touched && ctrl.value !== '';
  });

  readonly confirmPasswordHasError = computed(() => {
    this.passwordControlEvents();
    const confirmCtrl = this.passwordForm.controls.confirmNewPassword;
    const newCtrl = this.passwordForm.controls.newPassword;
    return this.passwordForm.hasError('passwordmatcherror') && confirmCtrl.touched && newCtrl.touched;
  });

  readonly showComplexityRequirements = computed(() => {
    this.passwordControlEvents();
    const current = this.passwordForm.controls.currentPassword;
    const newPass = this.passwordForm.controls.newPassword;
    return (current.invalid && current.touched) || (newPass.invalid && newPass.touched);
  });

  readonly isSamePasswordError = computed(() => {
    this.passwordControlEvents();
    const current = this.passwordForm.controls.currentPassword.value;
    const newPass = this.passwordForm.controls.newPassword.value;
    const touched = this.passwordForm.controls.currentPassword.touched && this.passwordForm.controls.newPassword.touched;
    return current !== '' && current === newPass && touched;
  });

  readonly isSubmitDisabled = computed(() => {
    this.passwordControlEvents();
    const current = this.passwordForm.controls.currentPassword.value;
    const newPass = this.passwordForm.controls.newPassword.value;
    return this.passwordForm.invalid || (current === newPass && current !== '');
  });



  changeUsername() {
    const newUsername = this.usernameForm.get("username")?.value;
    if (newUsername) {
        const usernameChangePayload: UsernameChangePayload = {
        username: newUsername,
        code: ''
      }
      this.userService.changeUsername(usernameChangePayload).subscribe({
        next: (data: AuthenticationResponse) => {
          if (data.mfaEnabled) {
            const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false, })
            modalRef.componentInstance.usernameChangePayload = usernameChangePayload;
            modalRef.result.then(result => {
              if (result === "success") {
                this.userService.setUsername(newUsername);
                this.alertService.addAlert("Username Successfully Changed", "success")
              }
            })
          }
          else {
            this.authService.setToken(data.jwtToken)
            this.userService.setUsername(newUsername);
            this.alertService.addAlert("Username Successfully Changed", "success")
          }
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {

        },
      })
    }
  }

  changeEmail() {
    this.modalService.open(ChangeEmail, { size: 'md', scrollable: true, centered: true, animation: false })
  }

  changePassword() {
    if (this.passwordForm.valid && !this.isSubmitDisabled()) {
      const passwordChangePayload: PasswordChangePayload = {
        code: '',
        newPassword: this.passwordForm.controls.newPassword.value,
        currentPassword: this.passwordForm.controls.currentPassword.value
      }
      this.userService.changePassword(passwordChangePayload).subscribe({
        next: (data: AuthenticationResponse) => {
          if (data.mfaEnabled) {
            const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false, })
            modalRef.componentInstance.passwordChangePayload = passwordChangePayload;
            modalRef.result.then(result => {
              if (result === "success") {
                this.alertService.addAlert("Password Successfully Changed", "success")
                this.passwordForm.get('newPassword')?.reset()
                this.passwordForm.get('currentPassword')?.reset()
                this.passwordForm.get('confirmNewPassword')?.reset()
              }
            })
          }
          else {
            this.alertService.addAlert("Password Successfully Changed", "success")
            this.passwordForm.get('newPassword')?.reset()
            this.passwordForm.get('currentPassword')?.reset()
            this.passwordForm.get('confirmNewPassword')?.reset()
          }
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {
        },
      })
    }
  }

  connectWallet(){
    this.modalService.open(PersonalWallet, { size: 'md', scrollable: true, centered: true , animation: false, }).result.then((result) => {
      if(result === "connecting Wallet"){
        this.connectWalletService.connectAccount().then(() => {
          const isConnected = this.connectWalletService.isConnected()
          if(isConnected){
            this.modalService.open(PersonalWallet, { size: 'md', scrollable: true, centered: true , animation: false}).result.then(result => {
              if(result === "personal wallet connected"){
                this.alertService.addAlert("Wallet Successfully Set", 'success')
              }
              else if(result === "connecting Wallet"){
                this.connectWallet()
              }
              else {
                this.alertService.addAlert(result, "danger")
              }
            })
          }
          else{
            this.connectWallet()
          }
        })
      }
    })
  }

  deleteUser() {
    const modalRef = this.modalService.open(Confirmation, { size: 'sm', scrollable: true, centered: true, animation: false })
    modalRef.componentInstance.message = "Are you sure you want to delete your account?"
    modalRef.result.then(result => {
      if (result === 'continue') {
          const code = ''
          this.userService.deleteUser(code).subscribe({
            next: (data: AuthenticationResponse) => {
              if (data.mfaEnabled) {
                const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false, })
                modalRef.componentInstance.code = code;
                modalRef.componentInstance.deleteUserBoolean = true;
                modalRef.result.then(result => {
                  if (result === "success") {
                    this.router.navigateByUrl('')
                    this.authService.logOut()
                    this.alertService.addAlert("Deletion Request Successful. Login within 30 days to undo Deletion Request", "success")
                  }
                })
              }
              else {
                this.router.navigateByUrl('')
                this.authService.logOut()
                this.alertService.addAlert("Account Successfully Deleted", "success")
              }
            },
            error: (err) => {
              this.alertService.addAlert(err, "danger")
            },
            complete: () => {

            },
          })
        }
      })
    }

  toggle2FA() {
    const code = ''
    this.userService.toggle2FA(code).subscribe({
      next: (data: AuthenticationResponse) => {
        if (data.mfaEnabled) {
          const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false, })
          modalRef.componentInstance.code = code;
          modalRef.result.then(result => {
            if (result === "Disabled") {
              this.userService.setTFA(false)
            }
          })
        }
        else {
          const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false, })
          modalRef.componentInstance.secretImageUrl = data.secretImageUri
          modalRef.componentInstance.code = code;
          modalRef.result.then(result => {
            if (result === "Enabled") {
              this.userService.setTFA(true)
            }
          })
        }
      },
      error: (err) => {
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {

      },
    })

  }

  private passwordMatchValidator(group: AbstractControl): ValidationErrors | null {
    const newPass = group.get('newPassword')?.value;
    const confirmPass = group.get('confirmNewPassword')?.value;
    return newPass === confirmPass ? null : { passwordmatcherror: true };
  }
}
