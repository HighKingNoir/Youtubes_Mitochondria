import { inject, Service } from '@angular/core';
import { AuthConfig, OAuthService } from 'angular-oauth2-oidc';
import { environment } from '../../../Environment/environment';
import { Router } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { BehaviorSubject } from 'rxjs';
import { AlertService } from '../Alert/alert-service';
import { AuthenticationService, GoogleLoginPayload, AuthenticationResponse } from '../Authentication/authentication-service';
import { ChannelService, StreamerInfo } from '../Channel/channel-service';

import { TwoFactorAuthentication } from '../../Components/Modals/TwoFactorAuthentication/two-factor-authentication/two-factor-authentication';
import { CreateChannelService } from '../Channel/CreateChannel/create-channel-service';
import { EditChannelService } from '../Channel/EditChannel/edit-channel-service';
import { EmailPopup } from '../../Components/Header/Modals/email/email-popup/email-popup';


const oAuthConfig: AuthConfig = {
    issuer: 'https://accounts.google.com',
    strictDiscoveryDocumentValidation: false,
    redirectUri: window.location.href,
    clientId: environment.Google_ClientID,
    scope: 'https://www.googleapis.com/auth/youtube.readonly https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email'
}

@Service()
export class GoogleAPIService {
    UserInfo!: UserInfo;
    userProfileSubject = new BehaviorSubject<UserInfo>(this.UserInfo);

    private readonly oAuthService = inject(OAuthService);
    private router = inject(Router);
    public alertService = inject(AlertService);
    private modalService = inject(NgbModal);
    private authService = inject(AuthenticationService);
    private createChannelService = inject(CreateChannelService);
    private editChannelService = inject(EditChannelService);
    private channelService = inject(ChannelService)

constructor(
) {
    this.oAuthService.configure(oAuthConfig);
    this.oAuthService.setupAutomaticSilentRefresh();
}

// -------------------------
// Public Methods
// -------------------------

addYoutubeChannel() {
    if(!!environment.Google_ClientID) {
        this.alertService.addAlert("Set Google_ClientID in environment.ts file", "danger");
        return;
    }
    this.oAuthService.scope = "https://www.googleapis.com/auth/youtube.readonly https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email";

    if (this.router.url.startsWith("/Change")) {
        this.oAuthService.redirectUri = environment.FrontEndURL + "Edit/Channel/Youtube";
    } else if (this.router.url.startsWith("/Channel")) {
        this.oAuthService.redirectUri = environment.FrontEndURL + "Add/Channel/Youtube";
    } else {
        this.oAuthService.redirectUri = environment.FrontEndURL + "Create/Channel/Youtube";
    }

    this.oAuthService.loadDiscoveryDocument().then(() => {
        this.oAuthService.tryLoginImplicitFlow().then(() => {
            this.oAuthService.initLoginFlow();
        });
    });
}

errorLoadingYoutubeChannel(errorMessage: string, redirectURL: string) {
    if (redirectURL.startsWith("/Change") || redirectURL.startsWith("/Channel")) {
        this.alertService.addAlert(errorMessage, "danger");
        this.router.navigateByUrl(redirectURL);
    } else {
        this.alertService.addAlert(errorMessage, "danger");
        this.router.navigateByUrl('/Create/Channel');
    }
}

getAccessToken(): string {
    return this.oAuthService.getAccessToken();
}

getIDToken(): string {
    return this.oAuthService.getIdToken();
}

getYoutubeAccount() {
    if(!!environment.Google_ClientID === false) {
        this.alertService.addAlert("Set Google_ClientID in environment.ts file", "danger");
        return;
    }
    this.oAuthService.scope = "https://www.googleapis.com/auth/youtube.readonly https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email";
    this.oAuthService.redirectUri = window.location.href;

    this.oAuthService.loadDiscoveryDocument().then(() => {
        this.oAuthService.tryLoginImplicitFlow().then(() => {
            this.oAuthService.initLoginFlow();
        });
    });
}

googleSignIn() {
    const oAuthLoginService = this.oAuthService;
    oAuthLoginService.scope = "https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email";

    oAuthLoginService.loadDiscoveryDocument().then(() => {
        oAuthLoginService.tryLoginImplicitFlow().then(() => {
            if (oAuthLoginService.hasValidAccessToken()) {
                oAuthLoginService.loadUserProfile().then(() => {
                    const googleLoginPayload: GoogleLoginPayload = {
                        googleJWT: this.getIDToken(),
                        code: ''
                    };

                    const redirectURL = localStorage.getItem("redirectURL");

                    this.authService.googleLogin(googleLoginPayload).subscribe({
                        next: (data: AuthenticationResponse) => {
                            this.handleGoogleLoginResponse(data, redirectURL, googleLoginPayload);
                        },
                        error: (error) => {
                            this.alertService.addAlert(error, 'danger');
                            this.router.navigateByUrl("");
                        }
                    });
                });
            }
        });
    });
}

initiateLoginFlow() {
    if(!!environment.Google_ClientID === false) {
        this.alertService.addAlert("Set Google_ClientID in environment.ts file", "danger");
        return;
    }
    localStorage.setItem("redirectURL", this.router.url);
    const oAuthLoginService = this.oAuthService;
    oAuthLoginService.scope = "https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email";
    oAuthLoginService.redirectUri = environment.FrontEndURL + "Login/Google";

    oAuthLoginService.loadDiscoveryDocument().then(() => {
        oAuthLoginService.tryLoginImplicitFlow().then(() => {
            oAuthLoginService.initLoginFlow();
        });
    });
}

isLoggedIn(): boolean {
    return this.oAuthService.hasValidAccessToken();
}

loadYoutubeAccount() {
    if(!!environment.Google_ClientID === false) {
        return;
    }
    this.oAuthService.scope = "https://www.googleapis.com/auth/youtube.readonly https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email";

    this.oAuthService.loadDiscoveryDocument().then(() => {
        this.oAuthService.tryLoginImplicitFlow().then(() => {
            if (this.oAuthService.hasValidAccessToken()) {
                this.oAuthService.loadUserProfile().then((userProfile) => {
                    this.userProfileSubject.next(userProfile as UserInfo);
                }).catch(() => this.logOut());
            }
        });
    }).catch(() => this.logOut());
}

loadYoutubeChannel(redirectURL: string) {
    if(!!environment.Google_ClientID === false) {
        this.alertService.addAlert("Set Google_ClientID in environment.ts file", "danger");
        return;
    }
    this.oAuthService.scope = "https://www.googleapis.com/auth/youtube.readonly https://www.googleapis.com/auth/userinfo.profile https://www.googleapis.com/auth/userinfo.email";

    this.oAuthService.loadDiscoveryDocument().then(() => {
        this.oAuthService.tryLoginImplicitFlow().then(() => {
            if (this.oAuthService.hasValidAccessToken()) {
                this.oAuthService.loadUserProfile().then((userProfile) => {
                    const youtubeChannel = userProfile as UserInfo;

                    const streamerInfo: StreamerInfo = {
                        streamerId: youtubeChannel.info.sub,
                        platform: 'Youtube',
                        username: youtubeChannel.info.name,
                        averageWeeklyViewers: 0,
                        youtubeChannelId: null
                    };

                    this.handleYoutubeChannelRedirect(streamerInfo, redirectURL);
                }).catch((error) => this.errorLoadingYoutubeChannel(error, redirectURL));
            }
        }).catch((error) => this.errorLoadingYoutubeChannel(error, redirectURL));
    }).catch((error) => this.errorLoadingYoutubeChannel(error, redirectURL));
}

logOut() {
    this.oAuthService.logOut();
}

  // -------------------------
  // Private Methods
  // -------------------------

  private handleGoogleLoginResponse(
    data: AuthenticationResponse,
    redirectURL: string | null,
    googleLoginPayload: GoogleLoginPayload
) {
    if (data.newUser) {
        if (data.invalidEmail) {
            const modalRef = this.modalService.open(EmailPopup, { size: 'md', scrollable: true, animation: false, centered: true });
            modalRef.componentInstance.email = data.email;
        } else {
            this.authService.setToken(data.jwtToken);
            this.oAuthService.logOut();
            this.router.navigateByUrl(redirectURL || '');
        }
    } else if (data.invalidEmail) {
        const modalRef = this.modalService.open(EmailPopup, { size: 'md', scrollable: true, animation: false, centered: true });
        modalRef.componentInstance.email = data.email;
    } else if (data.mfaEnabled) {
        const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true, animation: false });
        modalRef.componentInstance.googleLoginPayload = googleLoginPayload;
    } else {
        this.authService.setToken(data.jwtToken);
        this.oAuthService.logOut();
        this.router.navigateByUrl(redirectURL || '');
    }
  }

  private handleYoutubeChannelRedirect(streamerInfo: StreamerInfo, redirectURL: string) {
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
}

export interface UserInfo {
    info: {
        sub: string,
        email: string,
        name: string,
        picture: string
    }
}