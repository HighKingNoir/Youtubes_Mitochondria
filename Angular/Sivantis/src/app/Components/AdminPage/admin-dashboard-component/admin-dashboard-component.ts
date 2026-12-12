import { DecimalPipe } from '@angular/common';
import { Component, inject, input, model, OnDestroy, OnInit, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormGroup, FormBuilder } from '@angular/forms';
import { User } from '@reown/appkit';
import Chart from 'chart.js/auto';
import { Subscription, interval } from 'rxjs';
import { environment } from '../../../../Environment/environment';

import { ConnectWalletService } from '../../../Services/Blockchain/ConnectWalletService/connect-wallet-service';
import { PriceFeedService } from '../../../Services/Blockchain/PriceFeed/price-feed-service';

import { NumberFormatPipe } from '../../Pipe/number-format.pipe';

import { Channel } from '../../../Services/Channel/channel-service';
import { AdminService, AdminDashboardChartInfo, AdminDashboardToDoRecord, AdminDashboardChangesRecord } from '../../../Services/Admin/admin-service';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-admin-dashboard-component',
  imports: [NumberFormatPipe, DecimalPipe, RouterLink],
  templateUrl: './admin-dashboard-component.html',
  styleUrl: './admin-dashboard-component.css',
})
export class AdminDashboardComponent implements OnInit, OnDestroy {
  private adminDashboardService = inject(AdminService)
  private priceFeed = inject(PriceFeedService);
  private connectWalletService = inject(ConnectWalletService)
  private formBuilder = inject(FormBuilder)

  private CompanyWallet: string
  private TrustWallet: string 
  private MetaMaskWallet: string 
  private CoinBaseWallet: string 
  private ExodusWallet: string 
  private EnkryptWallet: string 
  private CryptoDotcomWallet: string

  CompanyWalletbalance = signal(0)
  TrustWalletbalance = signal(0)
  CoinBaseWalletbalance = signal(0)
  MetaMaskWalletbalance = signal(0)
  ExodusWalletbalance = signal(0)
  Enkryptbalance = signal(0)
  CryptoDotcomWalletbalance = signal(0)

  decentralandLogo = 'assets/decentraland-mana-logo.png'
  polygonLogo = "assets/matic-logo.png"
  activeDuration = 'year';
  MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  countdown = signal(60)
  private intervalSubscription?: Subscription;
  connectedWallet?: string;

  labelData: string[] = []
  manaValueData: number[] = []
  dollarValueData: number[] = []
  expenseData: number[] = []
  dashboardChartInfo: AdminDashboardChartInfo[] = []

  channelSearchForm: FormGroup;
  channelSearchResults: Channel[] = [];
  userSearchForm: FormGroup;
  userSearchResults: User[] = [];


  chart?: Chart;
  
  firstStageWallets: any[] = [];
  secondStageWallets: any[] = [];
  thirdStageWallets: any[] = [];
  currentIndex = 0;
  private toggleInterval?: any;

  adminDashboardToDoRecord: AdminDashboardToDoRecord = {
    channelRequestCount: 0,
    reportedContentCount: 0,
    failedLogCount: 0
  };

  adminDashboardChangesRecord: AdminDashboardChangesRecord = {
    manaThisMonth: 0,
    manaPercentageChange: 0,
    videosThisMonth: 0,
    videoPercentageChange: 0,
    usersThisMonth: 0,
    userPercentageChange: 0,
    channelsThisMonth: 0,
    channelPercentageChange: 0,
    transactionCountThisMonth: 0,
    transactionCountPercentageChange: 0,
    totalActiveChannels: 0,
    totalActiveVideos: 0,
    totalTransactions: 0,
    totalUsers: 0
  };

  constructor(){
    this.channelSearchForm = this.formBuilder.group({
      query: ['']
    });

    this.userSearchForm = this.formBuilder.group({
      query: ['']
    });
    
    if(environment.production){
      this.CompanyWallet = "0x5dd76AfEF498Fab393dC0115346B201033F6547C"
      this.TrustWallet = "0x804Fed826b3eFA941aeF994a523330934B8f2089"
      this.MetaMaskWallet = "0x5d496e6115F4d1f25F0304F43e37268e425fF2A8"
      this.CoinBaseWallet = "0xb44cb44F584FC22981980008d3a7e2b73b7949c0"
      this.ExodusWallet = "0x0c4E319bD9F0Fb1E41D5F954C9d8ad0ED4f408E9"
      this.EnkryptWallet = "0x7DbA5a5ECe2e99097C69F8f0FdAc8ab7E4260F7d"
      this.CryptoDotcomWallet = "0x1bA5DA7B6a3A6294b6336b79bCF80fE886CdCbc1"
    }
    else{
      this.CompanyWallet = "0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266"
      this.TrustWallet = "0x70997970C51812dc3A010C7d01b50e0d17dc79C8"
      this.MetaMaskWallet = "0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC"
      this.CoinBaseWallet = "0x90F79bf6EB2c4f870365E785982E1f101E93b906"
      this.ExodusWallet = "0x15d34AAf54267DB7D7c367839AAf71A00a2C6A65"
      this.EnkryptWallet = "0x9965507D1a55bcC2695C58ba16FB37d819B0A4dc"
      this.CryptoDotcomWallet = "0x976EA74026E726554dB657fA54763abd0C3a0aa9"
    }

    // Initialize the wallets array
    this.firstStageWallets = [
      {
        header: 'Trust',
        balance: this.TrustWalletbalance(),
        balanceKey: 'TrustWalletbalance'
      },
      {
        header: 'Base',
        balance: this.CoinBaseWalletbalance(),
        balanceKey: 'CoinBaseWalletaBlence'
      }
    ];
    this.secondStageWallets = [
      {
        header: 'Meta Mask ',
        balance: this.MetaMaskWalletbalance(),
        balanceKey: 'MetaMaskWalletbalance'
      },
      {
        header: 'Exodius',
        balance: this.ExodusWalletbalance(),
        balanceKey: 'ExodusWalletbalance'
      }
    ];
    this.thirdStageWallets = [
      {
        header: 'Enkrypt',
        balance: this.Enkryptbalance(),
        balanceKey: 'Enkryptbalance'
      },
      {
        header: 'Crypto.com',
        balance: this.CryptoDotcomWalletbalance(),
        balanceKey: 'CryptoDotcomWalletbalance'
      }
    ];
  }

  ngOnInit(): void {
    this.priceFeed.connect();
    this.getChanges()
    this.initialization()

    // Start the wallet toggling interval
    this.toggleInterval = setInterval(() => {
      this.currentIndex = (this.currentIndex + 1) % 2;
    }, 5000);
  }

  initialization(){
    interval(1000).subscribe(() => {
      if (this.countdown() > 0) {
        this.countdown.update(v => Math.max(0, v - 1));
      } else {
        this.getChanges();
        this.countdown.set(60);
      }
    });
  }

  ngOnDestroy(): void {
    this.priceFeed.disconnect();
    if (this.intervalSubscription) {
      this.intervalSubscription.unsubscribe();
    }
    if (this.toggleInterval) {
      clearInterval(this.toggleInterval);
    }
  }

  searchChannels() {
    const query = this.channelSearchForm.get('query')?.value;
    if(query){
      this.adminDashboardService.searchChannels(query).subscribe((results) => {
        this.channelSearchResults = results;
      });
    }
    
  }

  searchUsers() {
    const query = this.userSearchForm.get('query')?.value;
    if(query){
      this.adminDashboardService.searchUser(query).subscribe((results) => {
        this.userSearchResults = results;
      });
    }
    
  }

  private getChanges() {
    this.adminDashboardService.getChanges().subscribe((changes: AdminDashboardChangesRecord) => {
      this.adminDashboardChangesRecord = changes;
    });

    this.adminDashboardService.getTodo().subscribe((todo: AdminDashboardToDoRecord) => {
      this.adminDashboardToDoRecord = todo;
    });

    this.updatebalances();

    this.updateChart(this.activeDuration)
  }

  updatebalances(){
      this.connectWalletService.accountManaBalance(this.CompanyWallet).then(balance => {
        this.CompanyWalletbalance.set(balance);
      })
      this.connectWalletService.accountMaticbalance(this.TrustWallet).then(balance => {
        this.TrustWalletbalance.set(balance);
        this.firstStageWallets[0].balance = balance;
      })
      this.connectWalletService.accountMaticbalance(this.CoinBaseWallet).then(balance => {
        this.CoinBaseWalletbalance.set(balance);
        this.firstStageWallets[1].balance = balance;
      })
      this.connectWalletService.accountMaticbalance(this.MetaMaskWallet).then(balance => {
        this.MetaMaskWalletbalance.set(balance);
        this.secondStageWallets[0].balance = balance;
      })
      this.connectWalletService.accountMaticbalance(this.ExodusWallet).then(balance => {
        this.ExodusWalletbalance.set(balance);
        this.secondStageWallets[1].balance = balance;
      })
      this.connectWalletService.accountMaticbalance(this.EnkryptWallet).then(balance => {
        this.Enkryptbalance.set(balance)
        this.thirdStageWallets[0].balance = balance;
      })
      this.connectWalletService.accountMaticbalance(this.CryptoDotcomWallet).then(balance => {
        this.CryptoDotcomWalletbalance.set(balance)
        this.thirdStageWallets[1].balance = balance;
      })
  }

  updateChart(activeDuration: string){
    switch(activeDuration){
      case 'year': 
        this.yearChart()
      break;
      case 'month': 
        this.monthChart()
      break;
      case 'week': 
        this.weekChart()
      break;
    }
  }

  yearChart(){
    this.activeDuration = "year"
    this.adminDashboardService.getYearChart().subscribe(chartInfo => {
      this.dashboardChartInfo = chartInfo
      this.labelData = []
      this.manaValueData = []
      this.dollarValueData = []
      this.expenseData = []
      for(let index = 0; index < this.dashboardChartInfo.length; index++){
        this.labelData.push(this.dashboardChartInfo[index].label)
        this.manaValueData.push(this.dashboardChartInfo[index].manaValue)
        this.dollarValueData.push(this.dashboardChartInfo[index].manaValue * (this.MANA_PRICE() ?? 0))
        this.expenseData.push(this.dashboardChartInfo[index].expenses)
      }
      this.renderChart(this.labelData, this.manaValueData, this.dollarValueData, this.expenseData)
    })
  }

  monthChart(){
    this.activeDuration = "month"
    this.adminDashboardService.getMonthChart().subscribe(chartInfo => {
      this.dashboardChartInfo = chartInfo
      this.labelData = []
      this.manaValueData = []
      this.dollarValueData = []
      this.expenseData = []
      for(let index = 0; index < this.dashboardChartInfo.length; index++){
        this.labelData.push(this.dashboardChartInfo[index].label)
        this.manaValueData.push(this.dashboardChartInfo[index].manaValue)
        this.dollarValueData.push(this.dashboardChartInfo[index].manaValue * (this.MANA_PRICE() ?? 0))
        this.expenseData.push(this.dashboardChartInfo[index].expenses)
      }
      this.renderChart(this.labelData, this.manaValueData, this.dollarValueData, this.expenseData)
    })
  }

  weekChart(){
    this.activeDuration = "week"
    this.adminDashboardService.getWeekChart().subscribe(chartInfo => {
      this.dashboardChartInfo = chartInfo
      this.labelData = []
      this.manaValueData = []
      this.dollarValueData = []
      this.expenseData = []
      for(let index = 0; index < this.dashboardChartInfo.length; index++){
        this.labelData.push(this.dashboardChartInfo[index].label)
        this.manaValueData.push(this.dashboardChartInfo[index].manaValue)
        this.dollarValueData.push(this.dashboardChartInfo[index].manaValue * (this.MANA_PRICE() ?? 0))
        this.expenseData.push(this.dashboardChartInfo[index].expenses)
      }
      this.renderChart(this.labelData, this.manaValueData, this.dollarValueData, this.expenseData)
    })
  }


  renderChart(labelData: string[], manaValueData: number[], dollarValueData: number[], expenseData: number[]) {
    if(this.chart){
      this.chart.destroy()
    }
    this.chart = new Chart("canvas", {
      type: 'line',
      data: {
        labels: labelData,
        datasets: [{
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
        },
        {
          label: 'Matic Expenses',
          data: expenseData,
          borderWidth: 4,
          tension: 0.4,
        }
      ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          y: {
            beginAtZero: true
          }
        },
        plugins: {
          tooltip: {
            callbacks: {
              label: function (context) {
                return context.dataset.label + ' : ' + context.parsed.y;
              }
            }
          }
        }
      }
    });
  }

  connectWallet(){
    this.connectWalletService.connectAccount().then(() => {
      this.connectedWallet = this.connectWalletService.getConnectedAccount();
      this.updatebalances()
    });
  }


  formateTotals(value: number): string {
    if(value){
      if(value >= 1000000000){
      // Convert to billion format (X.XB)
      return (value / 1000000000).toFixed(2) + 'B';
      }
      else if (value >= 1000000) {
        // Convert to million format (X.XM)
        return (value / 1000000).toFixed(2) + 'M';
      } else if (value >= 1000) {
        // Convert to thousand format (X.XK)
        return (value / 1000).toFixed(2) + 'K';
      } 
        return value.toFixed(0)
    }
    return Number(0).toFixed(0)
  }

}

