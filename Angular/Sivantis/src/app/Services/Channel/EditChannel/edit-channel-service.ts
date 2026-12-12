import { inject, Service } from '@angular/core';
import { AlertService } from '../../Alert/alert-service';
import { AuthenticationService } from '../../Authentication/authentication-service';
import { Channel, ChannelData, ChannelService, StreamerInfo } from '../channel-service';

@Service()
export class EditChannelService {
    
    private channelData: ChannelData = {
        channelName: '',
        streamerInfo: []
    };

    private alertService = inject(AlertService)
    private channelService = inject(ChannelService)

    constructor() {
        this.loadFromLocalStorage();
    }

    addStreamerInfo(streamerInfo: StreamerInfo) {
        const exists = this.channelData.streamerInfo.some(existingInfo =>
            existingInfo.platform === streamerInfo.platform &&
            existingInfo.streamerId === streamerInfo.streamerId
        );

        if (exists) {
            this.alertService.addAlert("This Stream Info Was Already Added", "danger");
        } else {
            streamerInfo.username = this.extractText(streamerInfo.username);
            this.channelData.streamerInfo.push(streamerInfo);
            this.saveToLocalStorage();

            this.channelService.channelExist(streamerInfo.platform, streamerInfo.streamerId)
                .subscribe(exist => {
                    if (exist === 'true') {
                        this.alertService.addAlert(
                            "Another account already uses " +
                            streamerInfo.username +
                            " on " +
                            streamerInfo.platform,
                            "danger"
                        );
                    }
                });
        }
    }

    clearLocalStorage() {
        localStorage.removeItem('editChannelData');
    }

    removeStreamerInfo(indexToRemove: number) {
        if (indexToRemove >= 0 && indexToRemove < this.channelData.streamerInfo.length) {
            this.channelData.streamerInfo.splice(indexToRemove, 1);
        }
        this.saveToLocalStorage();
    }

    setChannel(channel: Channel) {
        this.channelData.streamerInfo = channel.streamerInfo;
        this.channelData.channelName = channel.channelName;
        this.saveToLocalStorage();
    }

    setStreamerInfo(streamerInfo: StreamerInfo[]) {
        this.channelData.streamerInfo = streamerInfo;
        this.saveToLocalStorage();
    }

    // -------------------------
    // Private Methods
    // -------------------------

    private extractText(input: string): string {
        const regex = /\(([^)]+)\)/;
        const match = input.match(regex);

        if (match) {
            return match[1];
        } else {
            const words = input.split(' ');
            return words[0];
        }
    }

    getStreamerInfo(): StreamerInfo[] {
        return [...this.channelData.streamerInfo]; // defensive copy
    }

    getChannelName(): string {
        return this.channelData.channelName; // defensive copy
    }

    private loadFromLocalStorage() {
        const data = localStorage.getItem('editChannelData');

        if (data) {
            const parsedData = JSON.parse(data);
            this.channelData.channelName = parsedData.channelName
            this.channelData.streamerInfo = parsedData.streamerInfo;
        }
    }

    private saveToLocalStorage() {
        localStorage.setItem('editChannelData', JSON.stringify(this.channelData));
    }
}
