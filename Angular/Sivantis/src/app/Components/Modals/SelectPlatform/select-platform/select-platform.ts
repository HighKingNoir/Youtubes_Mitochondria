import { Component } from '@angular/core';
import { GoogleAPIService } from '../../../../Services/GoogleApi/google-apiservice';
import { KickApiService } from '../../../../Services/KickAPI/kick-api-service';
import { TwitchApiService } from '../../../../Services/TwitchAPI/twitch-api-service';

@Component({
  selector: 'app-select-platform',
  imports: [],
  templateUrl: './select-platform.html',
  styleUrl: './select-platform.css',
})
export class SelectPlatform {
constructor(
    private googleAPIService:GoogleAPIService,
    private twitchAPIService: TwitchApiService,
    private kickAPIService: KickApiService,
  ){
    
  }

  addYoutube(){
    this.googleAPIService.addYoutubeChannel()
  }

  addTwitch(){
    this.twitchAPIService.redirectToTwitchAuthorization()
  }

  addKick(){
    this.kickAPIService.redirectToKickAuthorization()
  }
  
  }
