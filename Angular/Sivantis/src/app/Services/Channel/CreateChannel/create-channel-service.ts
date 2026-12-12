import { inject, Service } from '@angular/core';
import { AlertService } from '../../Alert/alert-service';
import { ChannelData, ChannelService, StreamerInfo } from '../channel-service';

@Service()
export class CreateChannelService {
    private channelData: ChannelData = {
        channelName: '',
        channelLogo: undefined,
        streamerInfo: []
    };

    private alertService = inject(AlertService);
    private channelService = inject(ChannelService);

    private readonly STORAGE_KEY = 'createChannelData';

    constructor(
    ) {
        this.loadFromLocalStorage();
    }

    // ======== GETTERS ========
  getChannelName(): string {
    return this.channelData.channelName;
  }

  getChannelLogo(): string | null | undefined {
    return this.channelData.channelLogo;
  }

  getStreamerInfo(): StreamerInfo[] {
    return [...this.channelData.streamerInfo]; // defensive copy
  }



    // ======== SETTERS ========
    setChannelName(channelName: string) {
        this.channelData.channelName = channelName.trim();
        this.saveToLocalStorage();
    }

    setChannelLogo(channelLogo: string | undefined) {
        this.channelData.channelLogo = channelLogo;
        this.saveToLocalStorage();
    }

    setStreamerInfo(streamerInfo: StreamerInfo[]) {
        this.channelData.streamerInfo = [...streamerInfo];
        this.saveToLocalStorage();
    }

    // ======== ADD STREAMER ========
    addStreamerInfo(streamerInfo: StreamerInfo) {
        const alreadyExists = this.channelData.streamerInfo.some(info =>
            info.platform === streamerInfo.platform &&
            info.streamerId === streamerInfo.streamerId
        );

        if (alreadyExists) {
            this.alertService.addAlert(
                "This stream info was already added",
                "danger"
            );
            return;
        }

        // Normalize username (extract inside parentheses)
        streamerInfo.username = this.extractText(streamerInfo.username);

        // Add
        this.channelData.streamerInfo.push(streamerInfo);
        this.saveToLocalStorage();
     
        this.channelService.channelExist(
            streamerInfo.platform,
            streamerInfo.streamerId
        ).subscribe(exist => {
            if (exist === 'true') {
                this.alertService.addAlert(
                    `Another account already uses ${streamerInfo.username} on ${streamerInfo.platform}`,
                    "danger"
                );
            }
        });
            
    }

    // ======== REMOVE STREAMER ========
    removeStreamerInfo(index: number) {
        if (index >= 0 && index < this.channelData.streamerInfo.length) {
            this.channelData.streamerInfo.splice(index, 1);
            this.saveToLocalStorage();
        }
    }

    // ======== LOCAL STORAGE ========
    private saveToLocalStorage() {
        localStorage.setItem(this.STORAGE_KEY, JSON.stringify(this.channelData));
    }

    private loadFromLocalStorage() {
        const data = localStorage.getItem(this.STORAGE_KEY);

        if (!data) return;

        try {
            const parsed: Partial<ChannelData> = JSON.parse(data);

            this.channelData.channelName = parsed.channelName ?? '';
            this.channelData.channelLogo = parsed.channelLogo;
            this.channelData.streamerInfo = Array.isArray(parsed.streamerInfo)
                ? [...parsed.streamerInfo]
                : [];
        } catch (e) {
            console.error("Corrupted localStorage data for CreateChannelService:", e);
            this.clearLocalStorage();
        }
    }

    clearLocalStorage() {
        localStorage.removeItem(this.STORAGE_KEY);
    }

    // ======== UTILS ========
    private extractText(input: string): string {
        // (name) → name
        const insideParens = input.match(/\(([^)]+)\)/);
        if (insideParens) return insideParens[1];

        // "name123 something" → "name123"
        return input.split(/\s+/)[0];
    }
}
