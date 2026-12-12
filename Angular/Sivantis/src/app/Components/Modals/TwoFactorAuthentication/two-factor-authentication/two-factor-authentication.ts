import { Component, Input, signal } from '@angular/core';
import { Router } from '@angular/router';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { GoogleLoginPayload, LoginRequestPayload, AuthenticationService, AuthenticationResponse } from '../../../../Services/Authentication/authentication-service';
import { ChangeEmailRequestPayload, PasswordChangePayload, PersonalWalletPayload, UsernameChangePayload, UserService } from '../../../../Services/User/user-service';
import { NgClass } from '@angular/common';
import { NgOtpInputModule } from 'ng-otp-input';

@Component({
  selector: 'app-two-factor-authentication',
  imports: [NgOtpInputModule, NgClass],
  templateUrl: './two-factor-authentication.html',
  styleUrl: './two-factor-authentication.css',
})
export class TwoFactorAuthentication {
  private otp = '';
  inputDigitLeft = signal("Enter code");
  btnStatus = signal("btn-gray");

  public configOptions = {
    length: 6,
    inputClass: 'digit-otp'
  }

  @Input() deleteUserBoolean = false;
  @Input() secretImageUrl?: string;
  @Input() code?: string;
  @Input() googleLoginPayload?: GoogleLoginPayload;
  @Input() usernameChangePayload?: UsernameChangePayload
  @Input() passwordChangePayload?: PasswordChangePayload
  @Input() personalWalletPayload?: PersonalWalletPayload
  @Input() loginRequestPayload?: LoginRequestPayload
  @Input() changeEmailRequestPayload?: ChangeEmailRequestPayload


  constructor(
    private userService: UserService,
    public alertService: AlertService,
    public activeModal: NgbActiveModal,
    private authService: AuthenticationService,
    private router: Router,
  ) {

  }

  onOtpChange(event: any) {
    this.otp = event;
    if (this.otp.length < this.configOptions.length) {
      this.inputDigitLeft.set(this.configOptions.length - this.otp.length + " digits left");
      this.btnStatus.set("btn-gray")
    }
    if (this.otp.length == this.configOptions.length) {
      this.inputDigitLeft.set("Send Code");
      this.btnStatus.set("btn-green")
      this.verifyCode()
    }
  }

  verifyCode() {
    if (this.inputDigitLeft() === "Send Code") {
        if (this.loginRequestPayload) {
          this.loginRequestPayload.code = this.otp;
          this.loginUser(this.loginRequestPayload)
        }
        else if (this.code !== undefined) {
          if (this.deleteUserBoolean) {
            this.deleteUser(this.otp)
          }
          else {
            this.toggle2FA(this.otp)
          }
        }
        else if (this.googleLoginPayload) {
          this.googleLoginPayload.code = this.otp;
          this.googleLogin(this.googleLoginPayload)
        }
        else if (this.usernameChangePayload) {
          this.usernameChangePayload.code = this.otp;
          this.changeUsername(this.usernameChangePayload)
        }
        else if (this.changeEmailRequestPayload) {
          this.changeEmailRequestPayload.code = this.otp
          this.changeEmail(this.changeEmailRequestPayload)
        }
        else if (this.passwordChangePayload) {
          this.passwordChangePayload.code = this.otp
          this.changePassword(this.passwordChangePayload)
        }
        else if (this.personalWalletPayload) {
          this.personalWalletPayload.code = this.otp
          this.changePersonalWallet(this.personalWalletPayload)
        }
    }

  }
  changeEmail(changeEmailRequestPayload: ChangeEmailRequestPayload) {
    this.userService.changeEmail(changeEmailRequestPayload).subscribe({
      next: () => {
        this.activeModal.close('success')
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => { }
    })
  }


  loginUser(loginRequestPayload: LoginRequestPayload) {
    this.authService.login(loginRequestPayload).subscribe({
      next: (data: AuthenticationResponse) => {
        this.authService.setToken(data.jwtToken);
        this.activeModal.close('success')
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => { }
    })
  }

  deleteUser(code: string) {
    this.userService.deleteUser(code).subscribe({
      next: () => {
        this.activeModal.close('success')
      },
      error: (err) => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
        this.alertService.addAlert(err, "danger")
      },
      complete: () => {

      }
    })
  }

  toggle2FA(code: string) {
    this.userService.toggle2FA(code).subscribe({
      next: (data) => {
        const authResponse: AuthenticationResponse = data;
        if (authResponse.mfaEnabled) {
          this.alertService.addAlert("Two Factor Authentication Enabled", "success")
          this.activeModal.close("Enabled")
        }
        else {
          this.alertService.addAlert("Two Factor Authentication Disabled", "success")
          this.activeModal.close("Disabled")
        }
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => {

      }
    })
  }

  googleLogin(googleLoginPayload: GoogleLoginPayload) {
    const redirectURL = localStorage.getItem("redirectURL")
    this.authService.googleLogin(googleLoginPayload).subscribe({
      next: (data) => {
        this.authService.setToken(data.jwtToken);
        this.activeModal.close('success')
        if (redirectURL) {
          this.router.navigateByUrl(redirectURL)
        }
        else {
          this.router.navigateByUrl("")
        }
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => {

      }
    })
  }

  changeUsername(usernameChangePayload: UsernameChangePayload) {
    this.userService.changeUsername(usernameChangePayload).subscribe({
      next: (data) => {
        this.authService.setToken(data.jwtToken);
        this.activeModal.close('success')
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => {

      }
    })
  }

  changePassword(passwordChangePayload: PasswordChangePayload) {
    this.userService.changePassword(passwordChangePayload).subscribe({
      next: () => {
        this.activeModal.close('success')
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => {

      }
    })
  }

  changePersonalWallet(personalWalletPayload: PersonalWalletPayload) {
    this.userService.setUserPersonalWallet(personalWalletPayload).subscribe({
      next: () => {
        this.activeModal.close('success')
      },
      error: () => {
        this.inputDigitLeft.set("Wrong Code");
        this.btnStatus.set("btn-red")
      },
      complete: () => {

      }
    })
  }


}


