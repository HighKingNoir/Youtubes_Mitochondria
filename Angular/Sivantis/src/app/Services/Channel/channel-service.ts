import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Service, signal } from '@angular/core';
import { toSignal, toObservable } from '@angular/core/rxjs-interop';
import { BehaviorSubject, switchMap, tap, catchError, of, scan, Observable, debounceTime, map } from 'rxjs';
import { environment } from '../../../Environment/environment';
import { AuthenticationService } from '../Authentication/authentication-service';
import { AsyncValidatorFn, AbstractControl, ValidationErrors } from '@angular/forms';

export interface Channel {
    channelId: string;
    ownerId: string;
    channelName: string;
    channelLogo: string;
    streamerInfo: Array<StreamerInfo>;
    isBanned: boolean;
    channelBanner: string
    channelDescription: string
    channelStatus: string
    createdAt: string;
    approvedDate: string
    nextAvailableResubmitDate: string
    nextAvailableChangeChannelNameDate: string
}

export interface StreamerInfo {
    streamerId: string;
    platform: string;
    username: string;
    averageWeeklyViewers: number;
    youtubeChannelId: string | null
}

export interface ChannelData {
    channelName: string;
    channelLogo?: string;
    streamerInfo: StreamerInfo[];
}

const ATHENA_URL = environment.BackendURL + "Channel";

@Service()
export class ChannelService {

    private httpClient = inject(HttpClient);
    private authService = inject(AuthenticationService);

    readonly minAWV: number = 1000;
    public maxNumberOfChannels = 1;
    public goldHypeCount = 2500;
    public cyanHypeCount = 1000;
    public redHypeCount = 500;
    public bronzeHypeCount = 100;
    isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });

    private userChannelsSubject = new BehaviorSubject<Array<Channel>>([]);
    userChannels$ = this.userChannelsSubject.asObservable();
    userChannelAWV = signal(0);

    getMinAWV(){
        return this.minAWV
    }

    validateChannelNameAvailability(): AsyncValidatorFn {
    return (control: AbstractControl): Observable<ValidationErrors | null> => {
      // Debounce user input for 300 milliseconds to reduce API requests
      return control.valueChanges.pipe(
        debounceTime(500),
        switchMap((channelName: string) => {
          if (!channelName || channelName === '') {
            // Username is empty; no need to make a request
            return of(null);
          }
          // Make an HTTP request to check Channel Name availability
          return this.httpClient.get(`${ATHENA_URL}/Exist/Channel/${channelName}`).pipe(
            map((notAvailable) => {
              if (notAvailable) {
                control.setErrors({ channelNameTaken: true })
                return of({ channelNameTaken: true }); // Channel Name is already taken
              } else {
                return of(null); // channelName is availabe
              }
            }),
            catchError(() => of(null)) // Handle errors gracefully
          );
        })
      );
    };
  }

    private userChannelsSignal = toSignal(
        toObservable(this.isLoggedIn).pipe(
            switchMap((loggedIn) => {
                if (loggedIn) {
                    return this.httpClient.get<Array<Channel>>(`${ATHENA_URL}/User/Channels`).pipe(
                        tap((channels) => {
                            this.userChannelsSubject.next(channels || []);
                            if (channels && channels.length > 0) {
                                const highestViewers = channels.at(0)?.streamerInfo.reduce((max, current) => {
                                    return current.averageWeeklyViewers > max ? current.averageWeeklyViewers : max;
                                }, 0);
                                this.userChannelAWV.set(highestViewers!);
                            }
                        }),
                        catchError((error) => {
                            console.error('Failed to fetch channels', error);
                            this.userChannelsSubject.next([]);
                            this.userChannelAWV.set(0);
                            return of([]);
                        })
                    );
                } else {
                    this.userChannelsSubject.next([]);
                    this.userChannelAWV.set(0);
                    return of([]);
                }
            })
        ),
        { initialValue: [] }
    );

    setChannel(channel: Channel){
        const channels: Channel[] = []
        channels.push(channel)
        this.userChannelsSubject.next(channels || []);
    }

    changeChannelName(channelId: string, newChannelName: string): Observable<any> {
      const changeChannelNameRequest: ChangeChannelNameRequest = {
        channelId: channelId,
        newChannelName: newChannelName
      }

      return this.httpClient.put(
        ATHENA_URL + '/ChangeName',
        changeChannelNameRequest,
        { responseType: 'text' }
        );
    }

    getChannels(feedType: string, page: number, approvedDate?: string, createdAt?: string): Observable<Channel[]> {
        let params = new HttpParams();
        let url: string;
        if (feedType === "Channels/Subscriptions"){
            url = `${ATHENA_URL}/User/Subscriptions`
            if (approvedDate) params = params.set('page', page);
        }
        else if (feedType === "Channels") {
            url = environment.BackendURL + `Unrestricted/Channels`
            if (approvedDate) params = params.set('approvedDate', approvedDate);
            if (createdAt) params = params.set('createdAt', createdAt);
        } else{
            throw new Error('Invalid Feed Stype.');
        }
        

        return this.httpClient.get<Channel[]>(url, { params });
    }

    newChannel(channelRequestPayload: ChannelRequestPayload): Observable<any> {
        return this.httpClient.post(
        ATHENA_URL + '/NewChannel',
        channelRequestPayload,
        { responseType: 'json' }
        );
    }
    
      getChannelByName(channelName: string): Observable<any> {
        return this.httpClient.get(
          ATHENA_URL + `/User/Channel/${channelName}`,
          { responseType: 'json' }
          );
      }

    getUpcomingChannelPurchases(channelIds: string[]): Observable<Record<string, number>> {
        let params = new HttpParams();
        channelIds.forEach(id => {
            params = params.append('channelIds', id);
        });
        return this.httpClient.get<Record<string, number>>(environment.BackendURL + 'Unrestricted/Channels/Purchases', { params });
    }

    batchPurchase(contentIds: string[]): Observable<Record<string, string>> {
        let params = new HttpParams();
        contentIds.forEach(id => {
            params = params.append('contentIds', id);
        });
        return this.httpClient.post<Record<string, string>>(`${ATHENA_URL}/Batch`, null, { params });
    }

    getUserSubscriptionsMin(page: number, size: number): Observable<Channel[]> {
        const params = new HttpParams()
            .set('page', page.toString())
            .set('size', size.toString());

        return this.httpClient.get<Channel[]>(`${ATHENA_URL}/User/Subscriptions/Min`, { params });
    }

    channelExist(platform: string, streamerID: string) {
        return this.httpClient.get(
            `${ATHENA_URL}/Exist/Channel/${platform}/${streamerID}`,
            { responseType: 'text' }
        );
    }

    addStreamerInfo(channelName: string, streamerInfo: StreamerInfo) {
        return this.httpClient.put(
            ATHENA_URL + '/Add',
            streamerInfo,
            { params: { channelName }, responseType: 'text' }
        );
    }

    payForContent(ChannelPaymentRequest: ChannelPaymentRequestPayload): Observable<any> {
        return this.httpClient.post(
            `${ATHENA_URL}/Pay`,
            ChannelPaymentRequest,
            { responseType: 'text' }
        );
    }

    watchNowPayLater(watchNowPayLaterRequestPayload: WatchNowPayLaterRequestPayload): Observable<any> {
        return this.httpClient.post(
            `${ATHENA_URL}/WatchNowPayLater`,
            watchNowPayLaterRequestPayload,
            { responseType: 'text' }
        );
    }
    
    resubmitChannel(resubmitChannelRequestPayload: ResubmitChannelRequestPayload): Observable<any> {
      return this.httpClient.put(
        ATHENA_URL + '/Resubmit',
        resubmitChannelRequestPayload,
        { responseType: 'text' }
      );
    }

    refundChannelContent(channelRefundPaymentRequest: ChannelPaymentRequestPayload): Observable<any> {
        return this.httpClient.post(
        `${ATHENA_URL}/Refund`,
        channelRefundPaymentRequest,
        { responseType: 'text' }
    );
  }

    getChannelPendingManaAmount(channelName: string): Observable<any> {
    return this.httpClient.get(
      `${ATHENA_URL}/Pending/Mana/${channelName}`,
      { responseType: 'json' }
    );
  }

    editChannel(editChannelRequestPayload: EditChannelRequestPayload) {
    return this.httpClient.put(
      `${ATHENA_URL}/Edit`,
      editChannelRequestPayload,
      { responseType: 'json' }
    );
  }

  subscribe(channelId: string) {
    const params = new HttpParams()
        .set('channelId', channelId)
    return this.httpClient.post(
      `${ATHENA_URL}/Subscribe`,
      params,
      { responseType: 'text' }
    );
  }

  unsubscribe(channelId: string) {
    return this.httpClient.delete(
      `${ATHENA_URL}/Unsubscribe/${channelId}`,
    );
  }

    removeStreamerInfo(channelName: string, indexToRemove: number) {
    return this.httpClient.put(
      ATHENA_URL + '/Remove',
      null,
      { params: { channelName, indexToRemove }, responseType: 'text' }
    );
  }

    exchangeCodeForToken(code: string, codeVerifier: string, redirectUri: string) {
    return this.httpClient.post(
      ATHENA_URL + "/Kick/Token",
      {
        code: code,
        codeVerifier: codeVerifier,
        redirectUri: environment.FrontEndURL + redirectUri + "/Kick"
      }
    );
  }
}

export interface ChannelRequestPayload{
  channelName:string;
  channelLogo:string;
  steamerInfo: StreamerInfo[];
}


export interface EditChannelRequestPayload{
  channelLogo:string;
  channelBanner:string;
  channelDescription:string;
  channelID: string;
  streamerLinks: Array<StreamerLinks>
}

export interface StreamerLinks {
  platform:string;
  username:string;
  youtubeChannelId:string;
}

export interface ChangeChannelNameRequest{
  channelId: string,
  newChannelName: string
}

export interface WatchNowPayLaterRequestPayload {
  channelId: string;
  contentId: string;
  paymentIncrements: number;
}

export interface ChannelPaymentRequestPayload {
  channelId: string
  contentId: string
}

export interface ResubmitChannelRequestPayload{
  channelName:string;
  steamerInfo: StreamerInfo[];
}