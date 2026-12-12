import { Component, Injector, OnDestroy, OnInit } from '@angular/core';
import { Login } from '../login/login';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ReCaptchaV3Service } from 'ng-recaptcha-2';
import { Observable, of, Subscription } from 'rxjs';
import { matchPassword } from '../../../../Directives/Validators/passwordMatch.validator';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService, SignUpRequestPayload } from '../../../../Services/Authentication/authentication-service';
import { GoogleAPIService } from '../../../../Services/GoogleApi/google-apiservice';
import { EmailPopup } from '../email/email-popup/email-popup';
import { environment } from '../../../../../Environment/environment';


@Component({
  selector: 'app-signup',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './signup.html',
  styleUrl: './signup.css',
})
export class Signup implements OnInit, OnDestroy{
  logo = "assets/Logo.png"
  GoogleLogo = "assets/GoogleLogo.png"
  isChecked = false;
  showPassword = false;
  showConfirmPassword = false;
  signinForm: FormGroup = new FormGroup({});
  recaptchaSubscription?: Subscription;

  readonly enabled = !!environment.ReCaptcha_Site_Key;

  constructor(
    private modalService: NgbModal, 
    private authService: AuthenticationService,
    public alertService: AlertService,
    private router: Router, 
    private googleAuthService:GoogleAPIService,
    private injector : Injector,
    private activeModal: NgbActiveModal,
  ){
    this.signinForm = new FormGroup({
      Username: new FormControl('', [Validators.required, Validators.pattern('^[a-zA-Z0-9_-]{3,15}$')], [this.authService.validateUsernameAvailability()]),
      Email: new FormControl('', [Validators.required, Validators.email], [this.authService.validateEmailAvailability()]),
      Password: new FormControl('', [Validators.required, Validators.pattern('^(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!*_])[A-Za-z0-9@#$%^&+=!*_]{8,20}$')]),
      ConfirmPassword: new FormControl('', [Validators.required]),
    },{validators:matchPassword});
    
  }

  ngOnInit(): void {
    this.googleAuthService.logOut()
  }

  ngOnDestroy() {
    if (this.recaptchaSubscription) {
      this.recaptchaSubscription.unsubscribe();
    }
  }

  logIn(){
    this.activeModal.close('Login')
    this.modalService.open(Login, { size: 'md', scrollable: true, centered: true , animation: false, })
  }

  togglePasswordVisibility() {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPasswordVisibility() {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  onChange(event: Event): void {
    this.isChecked = (event.target as HTMLInputElement).checked;
  }


  GoogleSignIn(){
    this.googleAuthService.initiateLoginFlow()
    
  }

  /*
  Registers user information
    On success, creates new user
    On failure, N/A
  */
  CreateAccount(){
    this.recaptchaSubscription = this.execute('registerCustomer').subscribe((recaptchaToken) => {
      const signUpRequestPayload: SignUpRequestPayload = {
        email: this.signinForm.get('Email')?.value,
        password: this.signinForm.get('Password')?.value,
        username: this.signinForm.get('Username')?.value,
        recaptchaToken: recaptchaToken,
      }
      this.authService.signup(signUpRequestPayload).subscribe({
        next: () => {},
        error: (err) => {
          this.alertService.addAlert(err, 'danger')
        },
        complete: () => {
          this.signinForm.reset()
          localStorage.setItem("redirectURL", this.router.url)
          const modalRef = this.modalService.open(EmailPopup, { size: 'md', scrollable: true, animation: false, centered: true });
          modalRef.componentInstance.email = signUpRequestPayload.email
        }
      })
    })
  }

    execute(action: string): Observable<string> {
      if (!this.enabled) return of('');
      return this.injector.get(ReCaptchaV3Service).execute(action);
    }
}
