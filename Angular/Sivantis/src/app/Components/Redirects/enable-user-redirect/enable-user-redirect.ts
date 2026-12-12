import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AlertService } from '../../../Services/Alert/alert-service';
import { AuthenticationService, AuthenticationResponse } from '../../../Services/Authentication/authentication-service';

@Component({
  selector: 'app-enable-user-redirect',
  imports: [],
  templateUrl: './enable-user-redirect.html',
  styleUrl: './enable-user-redirect.css',
})
export class EnableUserRedirect implements OnInit{

  constructor(
    private authService: AuthenticationService, 
    private route: ActivatedRoute, 
    private router: Router,
    public alertService:AlertService
  ){

  }

/*
  Verifies the user's email address
    On success, sets the user's 'enabled' status to true and return a JWT token
    On failure, N/A
  */
    ngOnInit(): void {
      //gets the userID from the url
      const redirectURL = localStorage.getItem("redirectURL")
      localStorage.removeItem("redirectURL")
      const secret = this.route.snapshot.params['secret'];
      this.authService.enableUser(secret).subscribe({
        next: (data:AuthenticationResponse) => {
          this.authService.setToken(data.jwtToken);
          if(redirectURL){
            this.router.navigateByUrl(redirectURL)
          }
          else{
            this.router.navigateByUrl("")
          }
        },
        error: (error) =>{
          this.alertService.addAlert(error, "danger")
          if(redirectURL){
            this.router.navigateByUrl(redirectURL)
          }
          else{
            this.router.navigateByUrl("")
          }
        },
        complete: () =>{

        },
      })

      

  }
  
}
