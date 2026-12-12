import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { toSignal, toObservable } from '@angular/core/rxjs-interop';
import { BehaviorSubject, switchMap, tap, catchError, of, Subject, Observable } from 'rxjs';
import { environment } from '../../../Environment/environment';
import { AuthenticationService } from '../Authentication/authentication-service';
import { Content } from '../Content/content-service';
import { Channel } from '../Channel/channel-service';

export interface Message {
    messageId: string,
    transactionHash: string | null,
    extraInfo: Array<string>
    hasRead: boolean,
    messageEnum: string
    creationDate: string
    userId: string | null
    contentId: string | null
    channelId: string | null
}

export type ContentMap = Record<string, Content>;
export type ChannelMap = Record<string, Channel>;

const ATHENA_URL = environment.BackendURL + "Message";

@Service()
export class MessageService {

    private httpClient = inject(HttpClient);
    
    private messageSubject = new Subject<Message>();
    message$ = this.messageSubject.asObservable();

    private allReadSubject = new BehaviorSubject<Boolean>(false);
    allRead$ = this.allReadSubject.asObservable();

    setMessage(newMessage: Message) {
      this.messageSubject.next(newMessage);
    }

    allMessagesRead(status: boolean) {
      this.allReadSubject.next(status);
    }

    getAllMessages(start: string | undefined): Observable<Message[]> {
    let params = new HttpParams();
    if (start) params = params.set('start', start);
    return this.httpClient.get<Message[]>(`${ATHENA_URL}/All`, { params });
  }

    markAsRead(messageId: string): Observable<any> {
    return this.httpClient.patch(`${ATHENA_URL}/Read/${messageId}`, null, {
      responseType: 'text'
    });
  }

    getRelatedContent(contentIds: string[]): Observable<ContentMap> {
    if (!contentIds || contentIds.length === 0) {
      return of({}); 
    }
      const params = new HttpParams().set('contentIds', contentIds.join(','));
      return this.httpClient.get<ContentMap>(`${ATHENA_URL}/Content`, { params });
    }

    getRelatedChannels(channelIds: string[]): Observable<ChannelMap> {
    if (!channelIds || channelIds.length === 0) {
      return of({}); 
    }
         const params = new HttpParams().set('channelIds', channelIds.join(','));
      return this.httpClient.get<ChannelMap>(`${ATHENA_URL}/Channel`, { params });
    }

}