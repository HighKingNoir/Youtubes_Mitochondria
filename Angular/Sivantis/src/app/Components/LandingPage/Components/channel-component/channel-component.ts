import { Component, computed, ElementRef, inject, linkedSignal, resource, signal, untracked, ViewChild } from '@angular/core';
import { filter, firstValueFrom, map } from 'rxjs';
import { ChannelService, Channel } from '../../../../Services/Channel/channel-service';
import { NgClass } from '@angular/common';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';


export interface CursorState {
  approvedDate?: string;
  createdAt?: string;
  page: number;
}

@Component({
  selector: 'app-channel-component',
  imports: [NgClass, RouterLink],
  templateUrl: './channel-component.html',
  styleUrl: './channel-component.css',
})
export class ChannelComponent {
  private channelService = inject(ChannelService);
  private router = inject(Router)
  private authService = inject(AuthenticationService);
  private alertService = inject(AlertService)
  private readonly pageSize = 50;

  readonly channelPurchases = signal<Record<string, number>>({});

  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });

  private getCleanPath(url: string): string {
    return url.split('?')[0].split('#')[0].replace(/^\//, '');
  }

  readonly feedTypeSignal = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map(event => {

        return this.getCleanPath(event.urlAfterRedirects);
      })
    ),
    { initialValue: this.getCleanPath(this.router.url) }
  );

  readonly cursorState = linkedSignal({
    source: () => this.feedTypeSignal(),
    computation: (): CursorState => ({page: 0})
  });

  readonly channelsResource = resource<Channel[], { page: number; approvedDate?: string; createdAt?: string }>({
    params: () => this.cursorState(),
    loader: async ({ params }) => {
      const channels = await firstValueFrom(
        this.channelService.getChannels(this.feedTypeSignal(), params.page, params.approvedDate, params.createdAt)
      );

      if (channels && channels.length > 0) {
        const channelIds = channels.map(c => c.channelId);
        try {
          const purchases = await firstValueFrom(
            this.channelService.getUpcomingChannelPurchases(channelIds)
          );

          this.channelPurchases.update(current => ({ ...current, ...purchases }));
        } catch (error) {
          console.error('Failed to fetch channel purchases', error);
        }
      }

      return channels;
    }
  });

  readonly channels = linkedSignal({
    source: () => ({
      feedType: this.feedTypeSignal(),
      newItems: this.channelsResource.value()
    }),
    computation: (source, previous): Channel[] => {
      const newItems = source.newItems;
      if (!newItems || newItems.length === 0) return previous?.value ?? [];

      const feedTypeChanged = !previous || previous.source.feedType !== source.feedType;

      if (feedTypeChanged) {
        return newItems;
      }

      const currentCursor = untracked(() => this.cursorState());

      if (!currentCursor.approvedDate || !previous?.value || previous.value.length === 0) {
        return newItems;
      }

      return [...previous.value, ...newItems];
    }
  });

  readonly hasMore = computed(() => {
    const latestBatch = this.channelsResource.value();
    return latestBatch ? latestBatch.length >= this.pageSize : false;
  });

  loadNextPage() {
    if (this.channelsResource.isLoading() || !this.hasMore()) return;

    const currentList = this.channels();
    if (!currentList || currentList.length === 0) return;

    const lastChannel = currentList[currentList.length - 1];

    this.cursorState.set({
      approvedDate: lastChannel.approvedDate,
      createdAt: lastChannel.createdAt,
      page: this.cursorState().page++
    });
  }

  private observer?: IntersectionObserver;

  @ViewChild('scrollSentinel') set scrollSentinel(element: ElementRef<HTMLElement> | undefined) {
    this.observer?.disconnect();

    if (element?.nativeElement) {
      this.observer = new IntersectionObserver(
        ([entry]) => entry.isIntersecting && this.loadNextPage(),
        { rootMargin: '250px' }
      );
      this.observer.observe(element.nativeElement);
    }
  }

  ngOnDestroy() {
    this.observer?.disconnect();
  }

  navigateToSubscriptions() {
    if (!this.isLoggedIn()) {
      this.alertService.addAlert('Logged in to view Subscriptions.', "danger");
    } else {
      this.router.navigate(['/Channels/Subscriptions']);
    }
  }

  getHypeClass(hypeCount: number) {
    if (hypeCount >= 20) return 'hype-level-5'; // Top Tier (Gold)
    if (hypeCount >= 10) return 'hype-level-4';
    if (hypeCount >= 5) return 'hype-level-3';
    if (hypeCount >= 3) return 'hype-level-2';
    return 'hype-level-1';
  }
}
