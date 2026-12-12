import { Component, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AlertService } from '../../../Services/Alert/alert-service';
import { ChannelService } from '../../../Services/Channel/channel-service';
import { EditChannelService } from '../../../Services/Channel/EditChannel/edit-channel-service';
import { GoogleAPIService } from '../../../Services/GoogleApi/google-apiservice';
import { KickApiService } from '../../../Services/KickAPI/kick-api-service';
import { TwitchApiService } from '../../../Services/TwitchAPI/twitch-api-service';

@Component({
  selector: 'app-edit-streamer-redirect',
  imports: [],
  templateUrl: './edit-streamer-redirect.html',
  styleUrl: './edit-streamer-redirect.css',
})
export class EditStreamerRedirect {
    private googleAPIService = inject(GoogleAPIService);
    private twitchAPIService = inject(TwitchApiService);
    private kickAPIService = inject(KickApiService);
    public alertService = inject(AlertService);
    private route = inject(ActivatedRoute);
    private router = inject(Router);
    private channelService = inject(ChannelService);
    private editChannelService = inject(EditChannelService);

  constructor(

  ){
    this.process()
  }

  process(){
    const editChannelData = localStorage.getItem('editChannelData')
    if(!editChannelData){
      this.router.navigateByUrl('/')
      this.alertService.addAlert("Failed to load Channel", "danger")
    }
    const platform: string = this.route.snapshot.params['platform'];
    const redirectURL = "/Change/Channel/" + this.editChannelService.getChannelName()
    switch (platform) {
      case 'Youtube':
          this.googleAPIService.loadYoutubeChannel(redirectURL)
        break;

      case 'Twitch':
        const twitchFragment = this.route.snapshot.fragment!;

        // Parse the fragment to extract parameters
        const twitchParams = new URLSearchParams(twitchFragment);
        const twitchAccessToken = twitchParams.get('access_token');
        if(twitchAccessToken){
          // Access and parse the id token (assuming it's a JWT)
          const idToken = twitchParams.get('id_token');
          if (idToken) {
            const idTokenPayload = this.parseJwt(idToken);
            // Access the sub claim from the ID Token
            const subClaim = idTokenPayload.sub;
            this.twitchAPIService.getTwitchChannel(twitchAccessToken, subClaim, redirectURL)
          }
          else{
            this.router.navigateByUrl(redirectURL)
            this.alertService.addAlert("Failed to add Twitch Channel", "danger")
          }
        }
        else{
          this.router.navigateByUrl(redirectURL)
          this.alertService.addAlert("Failed to add Twitch Channel", "danger")
        }
        
        break;

      case 'Kick':
        const kickCode = this.route.snapshot.queryParamMap.get('code');
        const codeVerifier = localStorage.getItem('pkce_code_verifier');
        if(codeVerifier){
          if(kickCode){
              this.channelService.exchangeCodeForToken(kickCode, codeVerifier,  redirectURL.replace(/^\//, '')).subscribe({
                next: (response:any) => {
                  const access_token = response.access_token;
                   this.kickAPIService.getKickChannel(access_token, redirectURL)
                },
                error: () => {
                  this.alertService.addAlert("Token exchange failed", "danger")
                  this.router.navigateByUrl(redirectURL)
                }
              });
          }
          else{
            this.alertService.addAlert("Failed to add Kick Channel", "danger")
            this.router.navigateByUrl(redirectURL)
          }
        }
        else{
          this.alertService.addAlert("Failed to add Kick Channel", "danger")
          this.router.navigateByUrl(redirectURL)
          
        }
        break;

      default:
        this.alertService.addAlert("Error Getting Streamer Info", "danger")
        this.router.navigateByUrl(redirectURL)
        break;
    }
  }

  parseJwt(token: string): any {
    const base64Url = token.split('.')[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    return JSON.parse(atob(base64));
  }
}
