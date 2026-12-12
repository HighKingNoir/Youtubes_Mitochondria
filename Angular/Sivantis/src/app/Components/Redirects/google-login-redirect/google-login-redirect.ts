import { Component, inject, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { GoogleAPIService } from '../../../Services/GoogleApi/google-apiservice';

@Component({
  selector: 'app-google-login-redirect',
  imports: [],
  templateUrl: './google-login-redirect.html',
  styleUrl: './google-login-redirect.css',
})
export class GoogleLoginRedirect implements OnInit{
  public googleAuthService = inject(GoogleAPIService);
  private router = inject(Router);

  showButton = false;
  

  ngOnInit(): void {
    this.googleAuthService.googleSignIn()
    setTimeout(() => {
      this.showButton = true;
    }, 3000);
  }

  back(){
    const redirectURL = localStorage.getItem("redirectURL")
    localStorage.removeItem("redirectURL")
    if(redirectURL){
      this.router.navigateByUrl(redirectURL)
    }
    else{
      this.router.navigateByUrl("")
    }
  }
}

