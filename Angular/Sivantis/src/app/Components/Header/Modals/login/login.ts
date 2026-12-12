import { Component, computed, DestroyRef, inject, Injector, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { NgbModal, NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { ReCaptchaV3Service } from 'ng-recaptcha-2';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService, LoginRequestPayload, AuthenticationResponse } from '../../../../Services/Authentication/authentication-service';
import { UserService } from '../../../../Services/User/user-service';
import { GoogleAPIService } from '../../../../Services/GoogleApi/google-apiservice';
import { Signup } from '../signup/signup';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TwoFactorAuthentication } from '../../../Modals/TwoFactorAuthentication/two-factor-authentication/two-factor-authentication';
import { ForgotPasswordPopup } from '../forgotPasswordPopup/forgot-password-popup/forgot-password-popup';
import { EmailPopup } from '../email/email-popup/email-popup';
import { environment } from '../../../../../Environment/environment';
import { Observable, of } from 'rxjs';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  readonly logo = "assets/Logo.png";
  readonly GoogleLogo = "assets/GoogleLogo.png";

  readonly enabled = !!environment.ReCaptcha_Site_Key;

username = signal('');
password = signal('');
showError = signal(false);
showPassword = signal(false);
loading = signal(false);

isFormValid = computed(() => this.username().trim().length > 0 && this.password().length > 0);

private authService = inject(AuthenticationService);
private route = inject(ActivatedRoute);
private userService = inject(UserService);
private googleAuthService = inject(GoogleAPIService);
public alertService = inject(AlertService);
private modalService = inject(NgbModal);
private injector = inject(Injector);
private activeModal = inject(NgbActiveModal);
private destroyRef = inject(DestroyRef);

redirectURL = this.route.snapshot.queryParams['redirectURL'] ?? null;

constructor() {
  localStorage.removeItem('token');
}

onSubmit() {
  if (!this.isFormValid() || this.loading()) return;
  this.loading.set(true);
  this.showError.set(false);
  this.execute('registerCustomer')
    .pipe(takeUntilDestroyed(this.destroyRef))
    .subscribe({
      next: (recaptchaToken) => {
        const loginRequestPayload: LoginRequestPayload = {
          username: this.username(),
          password: this.password(),
          code: '',
          recaptchaToken: recaptchaToken,
        };
        this.authService.login(loginRequestPayload).subscribe({
          next: (data: AuthenticationResponse) => {
            this.loading.set(false);

            if (data.mfaEnabled) {
              const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false });
              modalRef.componentInstance.loginRequestPayload = loginRequestPayload;
              modalRef.result.then(result => {
                if (result === "success") {
                  this.activeModal.close("Logged In");
                }
              });
            } else if (data.invalidEmail) {
              this.activeModal.close("Invalid Email");
              const modalRef = this.modalService.open(EmailPopup, { size: 'md', scrollable: true, animation: false, centered: true });
              modalRef.componentInstance.email = data.email;
            } else {
              this.authService.setToken(data.jwtToken);
              this.activeModal.close("Logged In");
            }
          },
          error: () => {
            this.loading.set(false);
            this.showError.set(true);
          }
        });

      },
      error: () => {
        this.loading.set(false);
        this.alertService.addAlert("Recaptcha failed", "danger");
      }
    });
  }

  execute(action: string): Observable<string> {
    if (!this.enabled) return of('');
    return this.injector.get(ReCaptchaV3Service).execute(action);
  }

  togglePasswordVisibility() {
    this.showPassword.update(show => !show);
  }

  createAccount() {
    this.activeModal.close('Sign Up');
    this.modalService.open(Signup, { size: 'md', scrollable: true, centered: true, animation: false });
  }

  GoogleSignIn() {
    this.googleAuthService.initiateLoginFlow();
  }

  forgotPassword() {
    this.activeModal.close('forgot')
    this.modalService.open(ForgotPasswordPopup, { size: 'md', scrollable: true, animation: false, centered: true });
  }
}