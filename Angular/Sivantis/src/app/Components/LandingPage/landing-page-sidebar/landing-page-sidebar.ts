import { NgClass } from '@angular/common';
import { AfterViewInit, Component, computed, ElementRef, inject, linkedSignal, OnDestroy, resource, signal, Signal, untracked, ViewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLinkActive, RouterLink, isActive, IsActiveMatchOptions, Router, NavigationEnd } from '@angular/router';
import { AuthenticationService } from '../../../Services/Authentication/authentication-service';
import { Channel, ChannelService } from '../../../Services/Channel/channel-service';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../Services/Alert/alert-service';
import { LimitedUsePolicy } from '../../Modals/limited-use-policy/limited-use-policy';
import { GetMoreMana } from '../../Modals/get-more-mana/get-more-mana';

import { LoadingPageTransferService } from '../Services/TransferService/loading-page-transfer-service';
import { filter, firstValueFrom, map } from 'rxjs';

@Component({
  selector: 'app-landing-page-sidebar',
  imports: [ RouterLink],
  templateUrl: './landing-page-sidebar.html',
  styleUrl: './landing-page-sidebar.css',
})
export class LandingPageSidebar implements OnDestroy {
  private authService = inject(AuthenticationService);
  private channelService = inject(ChannelService);
  private router = inject(Router)
  private modalService = inject(NgbModal)
  private alertService = inject(AlertService)
  readonly transferService = inject(LoadingPageTransferService)

  private page = signal(0);
  readonly pageSize = 50;

  private getCleanPath(url: string): string {
    return url.split('?')[0].split('#')[0].replace(/^\//, '');
  }

  readonly hasMoreSubs = signal(false);

  readonly feedTypeSignal = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map(event => {
        return this.getCleanPath(event.urlAfterRedirects);
      })
    ),
    { initialValue: this.getCleanPath(this.router.url) }
  );

  maxNumberOfChannels = this.channelService.maxNumberOfChannels;
  year: number = new Date().getFullYear();
  showAll = signal(false);

  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
  userChannels = toSignal(this.channelService.userChannels$, { requireSync: true });

  @ViewChild('scrollContainer') scrollContainer!: ElementRef<HTMLElement>;
  private observer?: IntersectionObserver;

  @ViewChild('scrollSentinel') set scrollSentinel(element: ElementRef<HTMLElement> | undefined) {
    this.observer?.disconnect();

    if (element?.nativeElement && this.scrollContainer?.nativeElement) {
      this.observer = new IntersectionObserver(
        ([entry]) => entry.isIntersecting && this.loadNextPage(),
        { root: this.scrollContainer.nativeElement, rootMargin: '100px' }
      );
      this.observer.observe(element.nativeElement);
    }
  }

  ngOnDestroy() {
    this.observer?.disconnect();
  }

  readonly subscriptionsResource = resource<Channel[], { loggedIn: boolean; page: number }>({
    params: () => ({
      loggedIn: this.isLoggedIn(),
      page: this.page(),
    }),
    loader: async ({ params }) => {
      if (!params.loggedIn) {
        return [];
      }
      return await firstValueFrom(this.channelService.getUserSubscriptionsMin(params.page, this.pageSize));
    }
  });

  subscriptionItems = linkedSignal({
    // Source reacts to both resource changes AND login state changes
    source: () => ({
      items: this.subscriptionsResource.value(),
      loggedIn: this.isLoggedIn()
    }),
    computation: ({ items, loggedIn }, previous): Channel[] => {
      // 1. When logged out, reset items and reset page
      if (!loggedIn) {
        untracked(() => this.page.set(0));
        return [];
      }

      // 2. Handle empty items
      if (!items || items.length === 0) return previous?.value ?? [];

      const currentPage = untracked(() => this.page());

      // 3. Reset or append items
      if (currentPage === 0 || !previous?.value || previous.value.length === 0) {
        return items;
      }

      return [...previous.value, ...items];
    }
  });

  addChannel(newChannel: Channel) {
    this.subscriptionItems.update((currentList = []) => {
      if (currentList.some((c) => c.channelId === newChannel.channelId)) {
        return currentList;
      }

      return [...currentList, newChannel].sort((a, b) =>
        a.channelName.localeCompare(b.channelName)
      );
    });
  }

  removeChannel(channelId: string) {
    this.subscriptionItems.update((currentList = []) =>
      currentList.filter((c) => c.channelId !== channelId)
    );
  }

  readonly hasMoreSubscriptions = computed(() => {
    const items = this.subscriptionsResource.value();
    if (!items) return true;
    return items.length >= this.pageSize;
  });

  loadNextPage() {
    if (this.subscriptionsResource.isLoading() || !this.hasMoreSubscriptions()) {
      return;
    }
    this.page.update(p => p + 1);
  }

  navigateToSettings(event: Event) {
    if (!this.isLoggedIn()) {
      this.alertService.addAlert('Logged in to view Settings.', "danger");
      event.preventDefault();
    } else {
      this.router.navigate(['/Settings']);
    }
  }

  createChannel(event: Event): void {
    if (!this.isLoggedIn()) {
      this.alertService.addAlert('Logged in to create Channel.', "danger");
      event.preventDefault();
    } else {
      this.router.navigate(['/Create/Channel']);
    }
  }

  toggleShowAll() {
    this.showAll.set(!this.showAll());
  }

  openLimitedUsePolicy() {
    this.modalService.open(LimitedUsePolicy, { size: 'sm', scrollable: true, centered: true, animation: false });
  }

  getMoreMana() {
    this.modalService.open(GetMoreMana, { size: 'md', scrollable: true, centered: true, animation: false, })
  }

  private readonly homePaths = new Set([
    '',
    'Inventions',
    'UpcomingReleases',
    'MostHyped',
    'Innovations',
    'ShortFilms',
    'Movies',
    'Sports',
    'Concerts'
  ]);

  readonly isActiveHomeRoute: Signal<boolean> = computed(() => {
    return this.homePaths.has(this.feedTypeSignal());
  });

  readonly isActiveChannelRoute: Signal<boolean> = computed(() => {
    const current = this.feedTypeSignal();
    return current === 'Channels' || current === 'Channels/Subscriptions';
  });

  readonly isActiveSettingsRoute: Signal<boolean> = computed(() => {
    return this.feedTypeSignal() === 'Settings';
  });

  readonly isActiveRankUpPassRoute: Signal<boolean> = computed(() => {
    return this.feedTypeSignal() === 'RankUp';
  });

  
}
