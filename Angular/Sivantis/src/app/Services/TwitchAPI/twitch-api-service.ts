import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../../../Environment/environment';
import { AlertService } from '../Alert/alert-service';
import { ChannelService, StreamerInfo } from '../Channel/channel-service';
import { CreateChannelService } from '../Channel/CreateChannel/create-channel-service';
import { EditChannelService } from '../Channel/EditChannel/edit-channel-service';

@Service()
export class TwitchApiService {

    private http = inject(HttpClient);
    private router = inject(Router);
    private createChannelService = inject(CreateChannelService);
    private editChannelService = inject(EditChannelService);
    private alertService = inject(AlertService);
    private channelService = inject(ChannelService);

    redirectUri = ''


  getTwitchChannel(accessToken: string,broadcaster_id: string, redirectURL:string) {
    if(!!environment.Twitch_ClientID === false) {
      this.alertService.addAlert("Set Twitch_ClientID in environment.ts file", "danger");
      return;
    }
    const headers = new HttpHeaders({
      'Client-ID': environment.Twitch_ClientID, 
      Authorization: `Bearer ${accessToken}`, // Replace with your access token if required
    });

    const apiUrl = `https://api.twitch.tv/helix/channels?broadcaster_id=${broadcaster_id}`;

    this.http.get(apiUrl, { headers }).subscribe({
      next: (response: any) => {
        const streamerInfo: StreamerInfo = {
          platform: "Twitch",
          streamerId: response.data[0].broadcaster_id,
          username: response.data[0].broadcaster_name,
          averageWeeklyViewers: 0,
          youtubeChannelId: null
        }
        if(redirectURL.startsWith("/Change")){
          this.editChannelService.addStreamerInfo(streamerInfo)
          this.router.navigateByUrl(redirectURL)
        }
        else if(redirectURL.startsWith("/Channel")){
          const channelName = redirectURL.split("/")[2]
          this.channelService.addStreamerInfo(channelName, streamerInfo).subscribe({
            next: () => {
                  this.alertService.addAlert("Streamer Info Added", "success")
                  this.router.navigateByUrl(redirectURL)
                },
            error: () => {
              this.alertService.addAlert("Failed to Add Streamer Info", "danger")
              this.router.navigateByUrl(redirectURL)
            },
            complete: () => {}
          });
        }
        else{
          this.createChannelService.addStreamerInfo(streamerInfo)
          this.router.navigateByUrl('/Create/Channel')
        }
      },
      error: (error) =>{
        if(redirectURL.startsWith("/Change") || redirectURL.startsWith("/Channel")){
          this.alertService.addAlert(error, "danger")
          this.router.navigateByUrl(redirectURL)
        }
        else{
          this.alertService.addAlert(error, "danger")
          this.router.navigateByUrl('/Create/Channel')
        }
      },
      complete() {

      },
    }
    );
  }

  redirectToTwitchAuthorization() {
    if(!!environment.Twitch_ClientID === false) {
      this.alertService.addAlert("Set Twitch_ClientID in environment.ts file", "danger");
      return;
    }
    if(this.router.url.startsWith("/Change")){
      this.redirectUri = "Edit/Channel/Twitch"
    }
    else if(this.router.url.startsWith("/Channel")){
      this.redirectUri = "Add/Channel/Twitch"
    }
    else {
      this.redirectUri = "Create/Channel/Twitch"
    }
    const params = new HttpParams()
      .set('client_id', environment.Twitch_ClientID)
      .set('redirect_uri', environment.FrontEndURL +  this.redirectUri)
      .set('response_type', "token id_token")
      .set('scope', 'openid');
  
    const twitchAuthorizationUrl = `https://id.twitch.tv/oauth2/authorize?${params.toString()}`;

    // Use the Angular Router to navigate to the Twitch authorization URL
    this.router.navigate(['/external-redirect', { externalUrl: twitchAuthorizationUrl }]);
  }
  }
