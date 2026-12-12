import { Routes } from '@angular/router';
import { LandingPage } from './Components/LandingPage/landing-page/landing-page';
import { FeedComponent } from './Components/LandingPage/Components/feed-component/feed-component';
import { SettingsComponent } from './Components/LandingPage/Components/settings-component/settings-component';
import { ChannelComponent } from './Components/LandingPage/Components/channel-component/channel-component';
import { ContentPage } from './Components/ContentPage/content-page/content-page';
import { CreatedContentComponent } from './Components/ContentPage/Components/created-content-component/created-content-component';
import { PurchasedBidComponent } from './Components/ContentPage/Components/purchased-bid-component/purchased-bid-component';
import { DashboardComponent } from './Components/ContentPage/Components/dashboard-component/dashboard-component';
import { Messages } from './Components/Messages/messages/messages';
import { AuctionComponent } from './Components/PurchasePage/auction-component/auction-component';
import { BuyComponent } from './Components/PurchasePage/buy-component/buy-component';
import { PayLaterComponent } from './Components/LandingPage/Components/pay-later-component/pay-later-component';
import { ChannelPage } from './Components/LandingPage/Components/ChannelPage/channel-page/channel-page';
import { AddStreamerRedirect } from './Components/Redirects/add-streamer-redirect/add-streamer-redirect';
import { EditStreamerRedirect } from './Components/Redirects/edit-streamer-redirect/edit-streamer-redirect';
import { ExternalRedirect } from './Components/Redirects/external-redirect/external-redirect';
import { GoogleLoginRedirect } from './Components/Redirects/google-login-redirect/google-login-redirect';
import { StreamerRedirect } from './Components/Redirects/streamer-redirect/streamer-redirect';
import { PrivacyPolicy } from './Components/Info/privacy-policy/privacy-policy';
import { Tos } from './Components/Info/tos/tos';
import { adminOnly } from './Services/AuthGuard/authorizedPersonnel';
import { AdminLogsComponent } from './Components/AdminPage/admin-logs-component/admin-logs-component';
import { AdminPage } from './Components/AdminPage/admin-page/admin-page';
import { AdminReportsComponent } from './Components/AdminPage/admin-reports-component/admin-reports-component/admin-reports-component';
import { AdminDashboardComponent } from './Components/AdminPage/admin-dashboard-component/admin-dashboard-component';
import { AdminChannelUpdates } from './Components/AdminPage/admin-channel-updates/admin-channel-updates/admin-channel-updates';
import { AdminChannelRequest } from './Components/AdminPage/admin-channel-request/admin-channel-request/admin-channel-request';
import { PayToRankUpComponent } from './Components/LandingPage/Components/pay-to-rank-up-component/pay-to-rank-up-component';
import { CreateChannel } from './Components/LandingPage/Components/create-channel/create-channel';
import { ResubmitChannel } from './Components/LandingPage/Components/resubmit-channel/resubmit-channel';
import { EnableUserRedirect } from './Components/Redirects/enable-user-redirect/enable-user-redirect';
import { ForgotPasswordRedirect } from './Components/Redirects/forgot-password-redirect/forgot-password-redirect';
import { TournamentComponent } from './Components/ContentPage/Components/tournament-component/tournament-component';
import { TournamentFeed } from './Components/LandingPage/Components/tournament-feed/tournament-feed';
import { AdminTournament } from './Components/AdminPage/admin-tournament/admin-tournament';

export const routes: Routes = [
    {path: 'info/TOS', component: Tos},
    {path: 'info/Privacy', component: PrivacyPolicy},
    {
        path: '',
        component: LandingPage, 
        children: [
            { path: '', component: FeedComponent },
            { path: 'Tournament', component: TournamentFeed },
            { path: 'Innovations', component: FeedComponent },
            { path: 'Inventions', component: FeedComponent },
            { path: 'ShortFilms', component: FeedComponent },
            { path: 'UpcomingReleases', component: FeedComponent },
            { path: 'MostHyped', component: FeedComponent },
            { path: 'Movies', component: FeedComponent },
            { path: 'Sports', component: FeedComponent },
            { path: 'Concerts', component: FeedComponent },
            { path: 'Settings', component: SettingsComponent },
            { path: 'Channels', component: ChannelComponent },
            { path: 'Channels/Subscriptions', component: ChannelComponent },
            { path: 'Cart', component: PayLaterComponent },
            { path: 'Channel/:name', component: ChannelPage},
            { path: 'RankUp', component: PayToRankUpComponent},
            {path:'Create/Channel', component: CreateChannel},
            {path:'Change/Channel/:name', component: ResubmitChannel},
        ]
    },
    {
        path: 'Content',
        component: ContentPage,
        children: [
            { path: '', component: CreatedContentComponent },
            { path: 'Purchased', component: PurchasedBidComponent },
            { path: 'Dashboard', component: DashboardComponent },
            { path: 'Tournament', component: TournamentComponent },
        ]
    },
    {path:'Messages', component: Messages},
    {path:'Auction/:id', component: AuctionComponent},
    {path:'Buy/:id', component: BuyComponent},

    {path:'Edit/Channel/:platform', component: EditStreamerRedirect },
    {path:'Add/Channel/:platform', component: AddStreamerRedirect },
    {path:'Create/Channel/:platform', component: StreamerRedirect},
    {path:'Login/Google', component: GoogleLoginRedirect},
    {path: 'external-redirect', component: ExternalRedirect},

    {path:'ForgotPassword/:secret', component: ForgotPasswordRedirect},  
    {path:'Enable/:secret', component: EnableUserRedirect},

    {
        path: 'AuthorizedUser',
        component: AdminPage,
        canActivate: [adminOnly],
        children: [
            { path: 'Logs', component: AdminLogsComponent },
            { path: 'Channels/Updates', component: AdminChannelUpdates },
            { path: 'Channels/Request', component: AdminChannelRequest },
            { path: 'Reports', component: AdminReportsComponent },
            { path: 'AdminDashboard', component: AdminDashboardComponent },
            { path: 'Tournament', component: AdminTournament },
        ]
    },

];
