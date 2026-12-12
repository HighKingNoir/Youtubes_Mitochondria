import { HttpClient, HttpParams, HttpHeaders } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../../../Environment/environment';
import { AlertService } from '../Alert/alert-service';
import { ChannelService, StreamerInfo } from '../Channel/channel-service';
import { CreateChannelService } from '../Channel/CreateChannel/create-channel-service';
import { EditChannelService } from '../Channel/EditChannel/edit-channel-service';

@Service()
export class KickApiService {
    private http = inject(HttpClient);
    private router = inject(Router);
    private createChannelService = inject(CreateChannelService);
    private editChannelService = inject(EditChannelService);
    private alertService = inject(AlertService);
    private channelService = inject(ChannelService);

private redirectUri = '';



  // -------------------------
  // Public Methods
  // -------------------------

  async redirectToKickAuthorization() {
    if(!!environment.Kick_ClientID === false) {
      this.alertService.addAlert("Set Kick_ClientID in environment.ts file", "danger");
      return;
    }
    this.setRedirectUriBasedOnRoute();

    const state = this.generateRandomState();
    localStorage.setItem('oauth_state', state);

    const { codeVerifier, codeChallenge } = await this.generateCodeVerifierAndChallenge();
    localStorage.setItem('pkce_code_verifier', codeVerifier);

    const params = new HttpParams()
      .set('client_id', environment.Kick_ClientID)
      .set('redirect_uri', this.redirectUri)
      .set('response_type', 'code')
      .set('scope', 'user:read')
      .set('state', state)
      .set('code_challenge', codeChallenge)
      .set('code_challenge_method', 'S256');

    const kickAuthorizationUrl = `https://id.kick.com/oauth/authorize?${params.toString()}`;
    this.router.navigate(['/external-redirect', { externalUrl: kickAuthorizationUrl }]);
  }

  getKickChannel(accessToken: string, redirectURL: string) {
    const headers = new HttpHeaders({ Authorization: `Bearer ${accessToken}` });
    const apiUrl = "https://api.kick.com/public/v1/users";

    this.http.get(apiUrl, { headers }).subscribe({
      next: (response: any) => {
        const streamerInfo: StreamerInfo = {
          platform: "Kick",
          streamerId: response.data[0].user_id,
          username: response.data[0].name,
          averageWeeklyViewers: 0,
          youtubeChannelId: null
        };

        this.handleKickChannelRedirect(streamerInfo, redirectURL);
      },
      error: (error) => this.handleError(error, redirectURL),
      complete: () => {}
    });
  }

  // -------------------------
  // Private Methods
  // -------------------------

  private setRedirectUriBasedOnRoute() {
    if (this.router.url.startsWith("/Change")) {
      this.redirectUri = environment.FrontEndURL + "Edit/Channel/Kick";
    } else if (this.router.url.startsWith("/Channel")) {
      this.redirectUri = environment.FrontEndURL + "Add/Channel/Kick";
    } else {
      this.redirectUri = environment.FrontEndURL + "Create/Channel/Kick";
    }
  }

  private handleKickChannelRedirect(streamerInfo: StreamerInfo, redirectURL: string) {
    if (redirectURL.startsWith("/Change")) {
      this.editChannelService.addStreamerInfo(streamerInfo);
      this.router.navigateByUrl(redirectURL);
    } else if (redirectURL.startsWith("/Channel")) {
      const channelName = redirectURL.split("/")[2];
      this.channelService.addStreamerInfo(channelName, streamerInfo).subscribe({
        next: () => {
          this.alertService.addAlert("Streamer Info Added", "success");
          this.router.navigateByUrl(redirectURL);
        },
        error: () => {
          this.alertService.addAlert("Failed to Add Streamer Info", "danger");
          this.router.navigateByUrl(redirectURL);
        }
      });
    } else {
      this.createChannelService.addStreamerInfo(streamerInfo);
      this.router.navigateByUrl('/Create/Channel');
    }
  }

  private handleError(error: any, redirectURL: string) {
    this.alertService.addAlert(error, "danger");
    if (redirectURL.startsWith("/Change") || redirectURL.startsWith("/Channel")) {
      this.router.navigateByUrl(redirectURL);
    } else {
      this.router.navigateByUrl('/Create/Channel');
    }
  }

  private generateCodeVerifierAndChallenge(): Promise<{ codeVerifier: string; codeChallenge: string }> {
    const codeVerifier = [...crypto.getRandomValues(new Uint8Array(32))]
      .map(b => b.toString(16).padStart(2, '0'))
      .join('');

    const encoder = new TextEncoder();
    const data = encoder.encode(codeVerifier);

    return crypto.subtle.digest('SHA-256', data).then((hashBuffer) => {
      const base64url = btoa(String.fromCharCode(...new Uint8Array(hashBuffer)))
        .replace(/\+/g, '-')
        .replace(/\//g, '_')
        .replace(/=+$/, '');
      return { codeVerifier, codeChallenge: base64url };
    });
  }

  private generateRandomState(): string {
    return [...crypto.getRandomValues(new Uint8Array(16))]
      .map(b => b.toString(16).padStart(2, '0'))
      .join('');
  }
  }
