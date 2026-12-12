import { Service } from '@angular/core';
import { Rerelease } from '../../Components/ContentPage/Modals/ReactivateVideo/reactivate-video/reactivate-video';

export interface EditRequestPayload{
    contentID: string,
    contentName: string,
    description: string,
    youtubeTrailerVideoID: string,
  }

export interface releaseDateInfo{
    year: number
    month: number
    day: number
}

@Service()
export class UploadVideoInfoService {
 editedVideo: EditRequestPayload = {
      contentID: '',
      contentName: '',
      description: '',
      youtubeTrailerVideoID: ''
    };
  newReleaseDate: releaseDateInfo = {
      year: 0,
      month: 0,
      day: 0
    };;
  youtubeAllVideoInfo!: any[];
  youtubeMainVideoInfo!: any;
  youtubeTrailerVideoInfo!: any

  rerelease: Rerelease = {
    releaseDate: {
      year: 0,
      month: 0,
      day: 0
    },
    numbBidders: 0,
    startingCost: 0
  }
  constructor() {}



  setRereleaseInfo(rerelease: Rerelease) {
    this.rerelease = rerelease;
  }
  
  getRereleaseInfo(): Rerelease {
    return this.rerelease;
  }

  // Public functions
  getEditedVideo(): EditRequestPayload {
    return this.editedVideo;
  }

  getNewReleaseDate(): releaseDateInfo {
    return this.newReleaseDate;
  }

  getSelectedMainYoutubeVideoInfo() {
    return this.youtubeMainVideoInfo;
  }

  getSelectedTrailerYoutubeVideoInfo() {
    return this.youtubeTrailerVideoInfo;
  }

  getYoutubeAllVideoInfo() {
    return this.youtubeAllVideoInfo;
  }

  setEditedVideo(
    video: EditRequestPayload
  ) {
    this.editedVideo = video;
  }

  setNewReleaseDate(
    newReleaseDate: releaseDateInfo
  ) {
    this.newReleaseDate = newReleaseDate;
  }

  setSelectedMainYoutubeVideoInfo(
    VideoInfo: any
  ) {
    this.youtubeMainVideoInfo = VideoInfo;
  }

  setSelectedTrailerVideoInfo(
    VideoInfo: any
  ) {
    this.youtubeTrailerVideoInfo = VideoInfo;
  }

  setYoutubeAllVideoInfo(
    VideoInfo: any[]
  ) {
    this.youtubeAllVideoInfo = VideoInfo;
  }
}
