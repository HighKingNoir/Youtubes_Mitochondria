import { Component } from '@angular/core';
import { FormGroup, FormControl, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, } from '@angular/router';
import { matchPassword } from '../../../Directives/Validators/passwordMatch.validator';
import { AlertService } from '../../../Services/Alert/alert-service';
import { AuthenticationService, ForgotPasswordPayload } from '../../../Services/Authentication/authentication-service';

@Component({
  selector: 'app-forgot-password-redirect',
  imports: [ReactiveFormsModule],
  templateUrl: './forgot-password-redirect.html',
  styleUrl: './forgot-password-redirect.css',
})
export class ForgotPasswordRedirect {
  showPassword = false;
  showConfirmPassword = false;
  forgotPasswordForm: FormGroup = new FormGroup({});
  errorMessage?: string;

  constructor(
    private route: ActivatedRoute,
    public alertService: AlertService,
    private authService: AuthenticationService,
    private router: Router, 
  ){
    this.forgotPasswordForm = new FormGroup({
      Password: new FormControl('', [Validators.required, Validators.pattern('^(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!*_])[A-Za-z0-9@#$%^&+=!*_]{8,20}$')]),
      ConfirmPassword: new FormControl('', [Validators.required]),
    },{validators:matchPassword});
  }


  togglePasswordVisibility() {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPasswordVisibility() {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  changePassword(){
    const forgotPasswordPayload: ForgotPasswordPayload = {
      newPassword: this.forgotPasswordForm.get('Password')?.value,
      username: '',
      secret: this.route.snapshot.params['secret']
    }
    const redirectURL = localStorage.getItem("redirectURL")
    this.authService.forgotPassword(forgotPasswordPayload).subscribe({
      next: () => {
        this.alertService.addAlert("Password Reset Successful", 'success')
        if(redirectURL){
          this.router.navigateByUrl(redirectURL)
        }
        else{
          this.router.navigateByUrl("")
        }
      },
      error: () => {
        this.errorMessage = "Invalid link. Check your email and click the latest one. If this doesn't work send another email request."
      },
      complete: () => {

      }
    })
      
  }
}
