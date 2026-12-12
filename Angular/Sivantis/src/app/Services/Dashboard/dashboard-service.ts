import { inject, Service } from '@angular/core';
import { Content } from '../Content/content-service';
import { environment } from '../../../Environment/environment';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';


export interface DashboardChangesRecord {
    manaThisWeek: number;
    manaPercentageChange: number;
    hypeThisWeek: number;
    hypePercentageChange: number;
    videosThisWeek: number;
    videoPercentageChange: number;
    getTop5Videos: Content[];
    getUpcomingVideos: Content[]
}

export interface DashboardChartInfo{
    label: string,
    value: number
}

const ATHENA_URL = environment.BackendURL + "Dashboard";

@Service()
export class DashboardService {
    private httpClient = inject(HttpClient);

    getChanges(): Observable<DashboardChangesRecord> {
        return this.httpClient.get<DashboardChangesRecord>(ATHENA_URL + `/Changes`, { responseType: 'json' });
    }

    getMonthChart(): Observable<DashboardChartInfo[]> {
        return this.httpClient.get<DashboardChartInfo[]>(ATHENA_URL + `/Chart/Month`, { responseType: 'json' });
    }

    getWeekChart(): Observable<DashboardChartInfo[]> {
        return this.httpClient.get<DashboardChartInfo[]>(ATHENA_URL + `/Chart/Week`, { responseType: 'json' });
    }

    getYearChart(): Observable<DashboardChartInfo[]> {
        return this.httpClient.get<DashboardChartInfo[]>(ATHENA_URL + `/Chart/Year`, { responseType: 'json' });
    }
}
