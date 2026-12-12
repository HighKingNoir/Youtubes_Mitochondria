import { Component, Input, OnInit, signal } from '@angular/core';
import { FormGroup, FormControl, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthenticationService, ForgotPasswordPayload, AuthenticationResponse } from '../../../../../Services/Authentication/authentication-service';

@Component({
  selector: 'app-forgot-password-popup',
  imports: [ReactiveFormsModule],
  templateUrl: './forgot-password-popup.html',
  styleUrl: './forgot-password-popup.css',
})
export class ForgotPasswordPopup implements OnInit {
  isResendDisabled = false;
  remainingTime = signal(60);
  usernameForm: FormGroup;
  invalidUsername = false

   email = signal('');


  constructor(
    private authService:AuthenticationService,
    private router: Router,
  ){
    localStorage.setItem("redirectURL", this.router.url)
    this.usernameForm = new FormGroup({
      username: new FormControl('', [Validators.required, Validators.pattern('^[A-Za-z0-9#]{3,20}$')]),
    });
  }
  
  ngOnInit(): void {
    // Check if the user should still wait (e.g., after a page reload)
    const lastSentTimestamp = localStorage.getItem('lastSentTimestamp');
    if (lastSentTimestamp) {
      const currentTime = Math.floor(Date.now() / 1000); // Current time in seconds
      const elapsedTime = currentTime - parseInt(lastSentTimestamp, 10);
      if (elapsedTime < this.remainingTime()) {
        this.startResendTimer(this.remainingTime() - elapsedTime);
      }
    }
  }

  submit(){
    const forgotPasswordPayload:ForgotPasswordPayload = {
      username: this.usernameForm.get('username')?.value,
      newPassword: null,
      secret: '',
    }
    this.authService.forgotPassword(forgotPasswordPayload).subscribe({
      next: (data:AuthenticationResponse) => {
        this.email.set(data.email)
      },
      error: () => {
        this.invalidUsername = true
      },
      complete: () => {
      }
    })
  }

  resendEmail() {
    this.isResendDisabled = true;
    this.startResendTimer(this.remainingTime());
    this.authService.resendForgotPasswordEmail(this.email()).subscribe(() => {
    })
    setTimeout(() => {
      this.isResendDisabled = false;
      localStorage.setItem('lastSentTimestamp', Math.floor(Date.now() / 1000).toString());
    }, 60000); 
  }

  private startResendTimer(seconds: number) {
    const interval = setInterval(() => {
      if (seconds > 0) {
        seconds--;
        this.remainingTime.set(seconds);
      } else {
        clearInterval(interval);
        this.isResendDisabled = false;
        this.remainingTime.set(60);
      }
    }, 1000);
  }
}

