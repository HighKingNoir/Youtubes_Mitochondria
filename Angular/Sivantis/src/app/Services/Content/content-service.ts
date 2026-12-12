import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Service, signal } from '@angular/core';
import { environment } from '../../../Environment/environment';
import { BehaviorSubject, firstValueFrom, Observable } from 'rxjs';
import { FeedData } from '../../Components/LandingPage/Components/feed-component/feed-component';
import { releaseDateInfo } from '../UploadVideoInfo/upload-video-info-service';
import { UserService } from '../User/user-service';

export interface Content {
    contentId: string;
    creatorID: string;
    contentName: string;
    youtubeMainVideoID: string | null;
    youtubeTrailerVideoID: string;
    numbBidders: number;
    description: string;
    startingCost: number;
    releaseDate: string;
    hype: number;
    contentType: string;
    thumbnail: string;
    contentEnum: string;
    isComplete: boolean;
    duration: number | null;
    youtubeUsername: string
    youtubeProfilePicture: string
    buyers: Buyer[];
    isViolator: boolean;
    sentEmails: boolean
    reportRate: number,
    activeDate: string | undefined;
    contentReports: ContentReport[];
    createdDate: string
}

export interface Buyer {
    buyerId: string;
    manaAmount: number;
}

export interface TournamentEntryPayload {
    type: string;
    name: string;
    youtubeLogo: string;
}

export interface TournamentEntry {
    tournamentEntryId: string;
    userId: string;
    type: string;
    name: string;
    likes: number;
    createdAt: string;
    youtubeLogo: string;
}

export interface ContentReport {
    reporterId: string;
    report: string;
    timeStamp: string;
    isResolved: boolean;
}

export interface PurchasePageResponse{
    content: Content;
    buyerMapping: Record<string, string>;
}

const ATHENA_URL = environment.BackendURL ;

@Service()
export class ContentService {
    private httpClient = inject(HttpClient);
    private userService = inject(UserService);
    
    readonly concertPrice: number = .1;
    readonly moviePrice: number = .2;
    readonly shortFilmPrice: number = .05;
    readonly sportsPrice: number = .1;

    readonly maxNumberOfBuyers = 50;

    private newContentCreatedSubject = new BehaviorSubject<Content | undefined>(undefined);
    newContentCreated$ = this.newContentCreatedSubject.asObservable();

    private newTournamentEntrySubject = new BehaviorSubject<TournamentEntry | undefined>(undefined);
    newTournamentEntry$ = this.newTournamentEntrySubject.asObservable();

    private payLaterSubject = new BehaviorSubject<number>(0);
    payLaterProfile$ = this.payLaterSubject.asObservable();

    setInitialPayLaterCount(count: number){
        this.payLaterSubject.next(count)
    }

    incrementPayLater(){
        this.payLaterSubject.next(this.payLaterSubject.getValue() + 1)
    }

    decrementPayLater(){
        this.payLaterSubject.next(this.payLaterSubject.getValue() - 1)
    }

    subtractFromCart(successfulPurchases: number){
        this.payLaterSubject.next(this.payLaterSubject.getValue() - successfulPurchases)
    }

    addCreatedContent(newContent: Content): void {
        this.userService.incrementVideosPosted()
        this.newContentCreatedSubject.next(newContent)
    }

    addTournamentEntry(newTournamentEntry: TournamentEntry): void {
        this.newTournamentEntrySubject.next(newTournamentEntry)
    }

    getFeed(feedData: FeedData): Observable<Content[]> {
        let params = new HttpParams();

        // Dynamically append non-null/undefined fields
        if (feedData.feedType) {
            params = params.set('feedType', feedData.feedType);
        }
        if (feedData.activeDate) {
            params = params.set('activeDate', feedData.activeDate);
        }
        if (feedData.hypeValue !== undefined && feedData.hypeValue !== null) {
            params = params.set('hypeValue', feedData.hypeValue.toString());
        }
        if (feedData.releaseDate) {
            params = params.set('releaseDate', feedData.releaseDate);
        }

        return this.httpClient.get<Content[]>(`${ATHENA_URL}Unrestricted/Feed`, { params });
    }

    getUserTournamentEntries(createdAt: string | undefined): Observable<TournamentEntry[]> {
        let params = new HttpParams();

        if (createdAt) {
            params = params.set('createdAt', createdAt);
        }
        return this.httpClient.get<TournamentEntry[]>(`${ATHENA_URL}Content/Tournament`, { params });
    }

    fetchContent(contentId: string, isAuction: boolean): Observable<PurchasePageResponse> {
        let params = new HttpParams();
      params = params.set('contentId', contentId);
      params = params.set('isAuction', isAuction);
      return this.httpClient.get<PurchasePageResponse>(`${ATHENA_URL}Unrestricted/Content`, { params });
  
    }

    sentVideo(
        sentVideoRequestPayload: SentVideoRequestPayload
    ): Observable<any> {
        return this.httpClient.patch(
        `${ATHENA_URL}Content/SentEmails`,
        sentVideoRequestPayload,
        { responseType: 'text' }
        );
    }

    getPayLaterExistence(contentId: string) {
        const params = new HttpParams().set('contentId', contentId);
        return this.httpClient.get<boolean>(`${ATHENA_URL}Content/PayLater/Exist`, { params });
    }

    checkPayLaterList(contentIds: string[]) {
        const params = new HttpParams().set('contentIds', contentIds.join(','));
        return this.httpClient.get<string[]>(`${ATHENA_URL}Content/PayLater/Check`, { params });
    }

    checkTournamentLikes(tournamentEntryIds: string[]) {
        const params = new HttpParams().set('tournamentEntryIds', tournamentEntryIds.join(','));
        return this.httpClient.get<string[]>(`${ATHENA_URL}Content/Tournament/Check`, { params });
    }

    addToPayLater(contentId: string) {
        const params = new HttpParams().set('contentId', contentId);
        
        return this.httpClient.post<string>(`${ATHENA_URL}Content/PayLater/Add`, null, { params });
    }

    removeFromPayLater(contentId: string) {
        const params = new HttpParams().set('contentId', contentId);
        return this.httpClient.post<string>(`${ATHENA_URL}Content/PayLater/Remove`, null, { params });
    }

    getPayLaterCount(){
        return this.httpClient.get<number>(`${ATHENA_URL}Content/PayLater/Count`, );
    }

    getTournamentFeed(seed: string, page: number, size: number): Observable<TournamentEntry[]> {
        const params = new HttpParams()
            .set('seed', seed)
            .set('page', page)
            .set('size', size);
        
        return this.httpClient.get<TournamentEntry[]>(`${ATHENA_URL}Unrestricted/Tournament/Feed`, { params });
    }

    createInDevelopmentContent(
        ContentRequestPayload: ContentRequestPayload
    ): Observable<any> {
        return this.httpClient.post(
        `${ATHENA_URL}Content/InDevelopment`,
        ContentRequestPayload,
        { responseType: 'json' }
        );
    }

    createCompleteContent(
        ContentRequestPayload: ContentRequestPayload
    ): Observable<any> {
    return this.httpClient.post(
      `${ATHENA_URL}Content/Complete`,
      ContentRequestPayload,
      { responseType: 'json' }
    );
  }
    editVideo(
        editRequestPayload: EditRequestPayload
    ): Observable<any> {
        return this.httpClient.put(
        `${ATHENA_URL}Content/Edit`,
        editRequestPayload,
        { responseType: 'text' }
        );
    }

      completeVideo(
        completeVideoRequestPayload: CompleteVideoRequestPayload
    ): Observable<any> {
        return this.httpClient.put(
         `${ATHENA_URL}Content/Complete/InDevelopment`,
        completeVideoRequestPayload,
        { responseType: 'text' }
        );
    }

    reactivateVideo(
        reactivateContentRequestPayload: ReactivateContentRequestPayload
    ): Observable<any> {
        return this.httpClient.put(
        `${ATHENA_URL}Content/Reactivate`,
        reactivateContentRequestPayload,
        { responseType: 'text' }
        );
    }

    submitTournamentEntry(
        tournamentEntryPayload: TournamentEntryPayload
    ): Observable<TournamentEntry> {
        return this.httpClient.post<TournamentEntry>(
            `${ATHENA_URL}Content/Tournament/Submit`,
            tournamentEntryPayload,
            { responseType: 'json' }
        );
    }

    toggleLike(
        entryId: string
    ): Observable<any> {
        return this.httpClient.post<boolean>(
            `${ATHENA_URL}Content/Tournament/${entryId}`,
            null,
            { responseType: 'json' }
        );
    }

      deleteCreatedContent(
        contentID: string
    ): Observable<any> {
        return this.httpClient.delete(
        `${ATHENA_URL}Content/Delete/${contentID}`,
        { responseType: 'text' }
        );
    }

    reportVideo(
        reportContentRequestPayload: ReportContentRequestPayload
    ) {
        return this.httpClient.patch(
        `${ATHENA_URL}Content/Report`,
        reportContentRequestPayload,
        { responseType: 'text' }
        );
    }
}

export interface SentVideoRequestPayload{
    contentID: string;
    messageID: string;
}

export interface ReportContentRequestPayload{
    contentID: string;
    report: string;
}

export interface ReactivateContentRequestPayload{
    contentID: string;
    releaseDate: releaseDateInfo;
    numbBidders: number,
    startingCost: number
}

export interface EditRequestPayload{
    contentID: string,
    contentName: string,
    description: string,
    youtubeTrailerVideoID: string,
  }

export interface ContentRequestPayload{
    contentType:string;
    contentName: string;
    youtubeMainVideoID: string | null;
    youtubeTrailerVideoID: string;
    numbBidders: number;
    description: string;
    startingCost: number;
    releaseDate: releaseDateInfo;    
    thumbnail: string;
    duration: number | null
    youtubeUsername: string
    youtubeProfilePicture: string 
    privacyStatus: string | null
    googleSubject: string;
    liveBroadcastContent: string
}

export interface CompleteVideoRequestPayload{
    contentID: string;
    privacyStatus: string;
    duration: string;
    youtubeMainVideoID: string;
}
