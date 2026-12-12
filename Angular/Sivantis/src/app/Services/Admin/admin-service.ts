import { inject, Service } from '@angular/core';
import { environment } from '../../../Environment/environment';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ContractLogs } from '../TransactionLogs/transaction-log-service';
import { Channel, StreamerInfo } from '../Channel/channel-service';
import { Content } from '../Content/content-service';

export interface AdminDashboardChartInfo{
    label: string;
    manaValue: number;
    expenses: number;
}

export interface AdminDashboardToDoRecord{
    failedLogCount: number;
    channelRequestCount: number;
    reportedContentCount: number;
}

export interface AdminDashboardChangesRecord{
    manaThisMonth: number;
    manaPercentageChange: number;
    videosThisMonth: number;
    videoPercentageChange: number;
    usersThisMonth: number;
    userPercentageChange: number;
    channelsThisMonth: number;
    channelPercentageChange: number;
    transactionCountThisMonth: number;
    transactionCountPercentageChange: number;
    totalUsers: number;
    totalActiveChannels: number;
    totalActiveVideos: number;
    totalTransactions: number;
}


const ATHENA_URL = environment.BackendURL + "Admin";

@Service()
export class AdminService {
    private httpClient = inject(HttpClient);
    private reportedContent!: Content;
    
    setReportedContent(content: Content) {
        this.reportedContent = content;
    }

    getReportedContent() {
        return this.reportedContent;
    }

    updateAverageWeeklyViewers(updateChannel: ChannelStreamerInfoRequestPayload) {
        return this.httpClient.put(
        ATHENA_URL + '/Channel/Update/AWV',
        updateChannel,
        { responseType: 'text' }
        );
    }

    getChannelNeedingUpdate(createdAt: string | undefined) {
        let params = new HttpParams();

        if (createdAt) {
            params = params.set('createdAt', createdAt);
        }

        return this.httpClient.get<Channel[]>(
            `${ATHENA_URL}/Channel/Update`,
            { params }
        );
    }

    disapproveChannel(disapproveChannelResponsePayload: DisapproveChannelResponsePayload): Observable<any> {
        return this.httpClient.put(
        ATHENA_URL + '/Request/Disapprove',
        disapproveChannelResponsePayload,
        { responseType: 'text' }
        );
    }

    approveChannel(approveChannel: ChannelStreamerInfoRequestPayload): Observable<any> {
        return this.httpClient.put(
        ATHENA_URL + '/Request/Approve',
        approveChannel,
        { responseType: 'text' }
        );
    }

    getChannelRequest(resubmissionDate: string | undefined) {
        let params = new HttpParams();

        if (resubmissionDate) {
            params = params.set('nextAvailableResubmitDate', resubmissionDate);
        }

        return this.httpClient.get<Channel[]>(
            `${ATHENA_URL}/Channel/Request`,
            { params }
        );
    }

    getLatestLogs(lastCreationDate: string | undefined) {
        let params = new HttpParams();

        if (lastCreationDate) {
            params = params.set('creationDate', lastCreationDate);
        }

        return this.httpClient.get<ContractLogs[]>(
            `${ATHENA_URL}/Logs/Latest`,
            { params }
        );
    }

    getFailedLogs(lastCreationDate: string | undefined) {
        let params = new HttpParams();

        if (lastCreationDate) {
            params = params.set('creationDate', lastCreationDate);
        }

        return this.httpClient.get<ContractLogs[]>(
            `${ATHENA_URL}/Logs/Failed`,
            { params }
        );
    }

    getChanges(): Observable<AdminDashboardChangesRecord> {
        return this.httpClient.get<AdminDashboardChangesRecord>(ATHENA_URL + `/Changes`, { responseType: 'json' });
    }

    getTodo(): Observable<AdminDashboardToDoRecord> {
        return this.httpClient.get<AdminDashboardToDoRecord>(ATHENA_URL + `/ToDo`, { responseType: 'json' });
    }

    getMonthChart(): Observable<AdminDashboardChartInfo[]> {
        return this.httpClient.get<AdminDashboardChartInfo[]>(ATHENA_URL + `/Chart/Month`, { responseType: 'json' });
    }

    getWeekChart(): Observable<AdminDashboardChartInfo[]> {
        return this.httpClient.get<AdminDashboardChartInfo[]>(ATHENA_URL + `/Chart/Week`, { responseType: 'json' });
    }

    getYearChart(): Observable<AdminDashboardChartInfo[]> {
        return this.httpClient.get<AdminDashboardChartInfo[]>(ATHENA_URL + `/Chart/Year`, { responseType: 'json' });
    }

      searchChannels(query: string): Observable<any> {
        return this.httpClient.get(`${ATHENA_URL}/Search/Channel?query=${query}`);
    }

    searchUser(query: string): Observable<any> {
        return this.httpClient.get(`${ATHENA_URL}/Search/User?query=${query}`);
    }

    resolveMultiFunctionContactLog(logId: string) {
        const params = new HttpParams().set('logID', logId);

        return this.httpClient.put<string>(
            `${ATHENA_URL}/Resolve/Multi`,
            {}, 
            { params }
        );
    }

    resolveBatchFunctionContactLog(logId: string) {
        const params = new HttpParams().set('logID', logId);

        return this.httpClient.put<string>(
            `${ATHENA_URL}/Resolve/Batch`,
            {}, 
            { params }
        );
    }

    resolveSingleFunctionContactLog(logId: string) {
        const params = new HttpParams().set('logID', logId);

        return this.httpClient.put<string>(
            `${ATHENA_URL}/Resolve/Single`,
            {}, 
            { params }
        );
    }

    splitMultiCall(logId: string) {
        const params = new HttpParams().set('logID', logId);

        return this.httpClient.put<string>(
            `${ATHENA_URL}/Resolve/Split`,
            {}, 
            { params }
        );
    }

    resolveContactLogOnChain(logId: string) {
        const params = new HttpParams().set('logID', logId);

        return this.httpClient.put<string>(
            `${ATHENA_URL}/Resolve/OnChain`,
            {}, 
            { params }
        );
    }

    ignoreAllReports(
    resolveReportRequestPayload: ResolveReportRequestPayload
  ) {
    return this.httpClient.patch(
      `${ATHENA_URL}/Report/Ignore/All`,
      resolveReportRequestPayload,
      { responseType: 'json' }
    );
  }

  ignoreReport(
    resolveReportRequestPayload: ResolveReportRequestPayload
  ) {
    return this.httpClient.patch(
      `${ATHENA_URL}/Report/Ignore`,
      resolveReportRequestPayload,
      { responseType: 'json' }
    );
  }

  resolveAllReports(
    resolveReportRequestPayload: ResolveReportRequestPayload
  ) {
    return this.httpClient.patch(
      `${ATHENA_URL}/Report/Resolve/All`,
      resolveReportRequestPayload,
      { responseType: 'json' }
    );
  }

  resolveReport(
    resolveReportRequestPayload: ResolveReportRequestPayload
  ) {
    return this.httpClient.patch(
      `${ATHENA_URL}/Report/Resolve`,
      resolveReportRequestPayload,
      { responseType: 'json' }
    );
  }

  viewReports(createdDate: string, reportRate: number | undefined) {
    let params = new HttpParams();

    if (createdDate && reportRate) {
        params = params.set('createdDate', createdDate);
        params = params.set('reportRate', reportRate);
    }

    return this.httpClient.get<Content[]>(
        `${ATHENA_URL}/Report/View`,
        { params }
    );
  }

}

export interface DisapproveChannelResponsePayload{
  channelID: string,
  reason: string,
}

export interface ChannelStreamerInfoRequestPayload{
  channelId: string
  streamerInfo: StreamerInfo[];
}

export interface ResolveReportRequestPayload{
    contentID: string;
    reporterIDs: Array<string>;
}