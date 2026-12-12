import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import Chart from 'chart.js/auto';
import { Subscription, interval } from 'rxjs';
import { PriceFeedService } from '../../../../Services/Blockchain/PriceFeed/price-feed-service';
import { DashboardService, DashboardChartInfo, DashboardChangesRecord } from '../../../../Services/Dashboard/dashboard-service';
import { FormateDatePipe } from '../../../Pipe/FormateDate.pipe';
import { NumberFormatPipe } from '../../../Pipe/number-format.pipe';
import { UserService } from '../../../../Services/User/user-service';
import { ChannelService } from '../../../../Services/Channel/channel-service';
import { NgClass } from '@angular/common';

@Component({
  selector: 'app-dashboard-component',
  imports: [FormateDatePipe, NumberFormatPipe, NgClass],
  templateUrl: './dashboard-component.html',
  styleUrl: './dashboard-component.css',
})
export class DashboardComponent implements OnInit, OnDestroy {
    private dashboardService = inject(DashboardService)
    private userService = inject(UserService);
    private priceFeed = inject(PriceFeedService);
    private channelService = inject(ChannelService)

  private goldHypeCount = this.channelService.goldHypeCount;
  private cyanHypeCount = this.channelService.cyanHypeCount;
  private redHypeCount = this.channelService.redHypeCount;
  private bronzeHypeCount = this.channelService.bronzeHypeCount; 

  // Public Variables (Alphabetical)
  activeDuration = 'year';
  countdown = signal(180);
  decentralandLogo = 'assets/decentraland-mana-logo.png';
  HypeCap = [1000 , 5000, 10000, 25000, 50000, 100000, 250000, 500000, 1000000, 999999999];
  MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  SivantisToken = "assets/SivantisToken.png";
  Titles = ["Apprentice", "Sentinel", "Crusader", "Enforcer", "Templar", "Paladin", "Prodigy", "Titan", "Champion", "High King", "Emperor"];
  labelData: string[] = [];
  manaValueData: number[] = [];
  dollarValueData: number[] = [];
  dashboardChartInfo: DashboardChartInfo[] = [];
  chart?: Chart;

  User = toSignal(this.userService.userProfile$, { requireSync: true });

  dashboardChangesRecord: DashboardChangesRecord = {
    manaThisWeek: 0,
    manaPercentageChange: 0,
    hypeThisWeek: 0,
    hypePercentageChange: 0,
    videosThisWeek: 0,
    videoPercentageChange: 0,
    getTop5Videos: [],
    getUpcomingVideos: [],
  };

  // Private Variables (Alphabetical)
  private intervalSubscription?: Subscription;

  // Lifecycle Hooks
  ngOnInit(): void {
    this.priceFeed.connect()
    this.getChanges();

    interval(1000).subscribe(() => {
      if (this.countdown() > 0) {
        this.countdown.update(v => Math.max(0, v - 1));
      } else {
        this.getChanges();
        this.countdown.set(180);
      }
    });
  }

  ngOnDestroy(): void {
    if (this.intervalSubscription) {
      this.intervalSubscription.unsubscribe();
    }
    this.priceFeed.disconnect();
  }

  // Public Functions (Alphabetical)
  monthChart() {
    this.activeDuration = "month";
    this.dashboardService.getMonthChart().subscribe((chartInfo: DashboardChartInfo[]) => {
      this.labelData = [];
      this.manaValueData = [];
      this.dollarValueData = [];

      chartInfo.forEach(info => {
        this.labelData.push(info.label);
        this.manaValueData.push(info.value);
        this.dollarValueData.push(info.value * (this.MANA_PRICE() ?? 0));
      });

      this.renderChart(this.labelData, this.manaValueData, this.dollarValueData);
    });
  }

  renderChart(labelData: string[], manaValueData: number[], dollarValueData: number[]) {
    if (this.chart) {
      this.chart.destroy();
    }
    this.chart = new Chart("canvas", {
      type: 'line',
      data: {
        labels: labelData,
        datasets: [
          {
            label: 'Mana',
            data: manaValueData,
            borderWidth: 4,
            tension: 0.4,
          },
          {
            label: 'Dollar',
            data: dollarValueData,
            borderWidth: 4,
            tension: 0.4,
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: { y: { beginAtZero: true } },
        plugins: {
          tooltip: {
            callbacks: {
              label: function(context) {
                return context.dataset.label + ' : ' + context.parsed.y;
              }
            }
          }
        }
      }
    });
  }

  updateChart(activeDuration: string) {
    switch(activeDuration) {
      case 'year': this.yearChart(); break;
      case 'month': this.monthChart(); break;
      case 'week': this.weekChart(); break;
    }
  }

  weekChart() {
    this.activeDuration = "week";
    this.dashboardService.getWeekChart().subscribe((chartInfo: DashboardChartInfo[]) => {
      this.labelData = [];
      this.manaValueData = [];
      this.dollarValueData = [];
      chartInfo.forEach(info => {
        this.labelData.push(info.label);
        this.manaValueData.push(info.value);
        this.dollarValueData.push(info.value * (this.MANA_PRICE() ?? 0));
      });
      this.renderChart(this.labelData, this.manaValueData, this.dollarValueData);
    });
  }

  yearChart() {
    this.activeDuration = "year";
    this.dashboardService.getYearChart().subscribe((chartInfo: DashboardChartInfo[]) => {
      this.labelData = [];
      this.manaValueData = [];
      this.dollarValueData = [];
      chartInfo.forEach(info => {
        this.labelData.push(info.label);
        this.manaValueData.push(info.value);
        this.dollarValueData.push(info.value * (this.MANA_PRICE() ?? 0));
      });
      this.renderChart(this.labelData, this.manaValueData, this.dollarValueData);
    });
  }

    getHypeClass(hypeCount: number) {
    if (hypeCount >= this.goldHypeCount) return 'hype-level-5'; // Top Tier (Gold)
    if (hypeCount >= this.cyanHypeCount) return 'hype-level-4';
    if (hypeCount >= this.redHypeCount) return 'hype-level-3';
    if (hypeCount >= this.bronzeHypeCount) return 'hype-level-2';
    return 'hype-level-1';
  } 

  // Private Functions
  private getChanges() {
    this.dashboardService.getChanges().subscribe((changes: DashboardChangesRecord) => {
      this.dashboardChangesRecord = changes;
    });

    this.updateChart(this.activeDuration);
  }
}
