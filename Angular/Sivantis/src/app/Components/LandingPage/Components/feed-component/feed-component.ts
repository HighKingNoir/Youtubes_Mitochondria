import { AfterViewInit, Component, computed, ElementRef, inject, linkedSignal, OnDestroy, resource, signal, untracked, ViewChild, WritableSignal } from '@angular/core';
import { ChannelService } from '../../../../Services/Channel/channel-service';

import { toSignal } from '@angular/core/rxjs-interop';
import { Content, ContentService } from '../../../../Services/Content/content-service';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter, firstValueFrom, map } from 'rxjs';
import { FormateDatePipe } from "../../../Pipe/FormateDate.pipe";
import { NumberFormatPipe } from "../../../Pipe/number-format.pipe";
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { NgbDropdownModule } from '@ng-bootstrap/ng-bootstrap';
import { LoadingPageTransferService } from '../../Services/TransferService/loading-page-transfer-service';
import { NgClass } from '@angular/common';

export interface FeedData {
  feedType: string;
  activeDate?: string;
  hypeValue?: number;
  releaseDate?: string;
}

export interface CursorState {
  activeDate?: string;
  releaseDate?: string;
  hypeValue?: number;
}

export interface FeedRequestState {
  page: number;
  cursor?: CursorState;
}

@Component({
  selector: 'app-feed-component',
  imports: [RouterLink, FormateDatePipe, NumberFormatPipe, NgbDropdownModule, NgClass],
  templateUrl: './feed-component.html',
  styleUrl: './feed-component.css',
})
export class FeedComponent implements AfterViewInit, OnDestroy {
  private channelService = inject(ChannelService);
  private contentService = inject(ContentService);
  private authService = inject(AuthenticationService);
  private router = inject(Router);
  private alertService = inject(AlertService);
  private loadingPageTransferService = inject(LoadingPageTransferService);

  private payLaterMap = new Map<string, boolean>();
  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
  private pageSize = 50;

  private goldHypeCount = this.channelService.goldHypeCount;
  private cyanHypeCount = this.channelService.cyanHypeCount;
  private redHypeCount = this.channelService.redHypeCount;
  private bronzeHypeCount = this.channelService.bronzeHypeCount; 

  private getCleanPath(url: string): string {
    return url.split('?')[0].split('#')[0].replace(/^\//, '');
  }

  userChannel = toSignal(this.channelService.userChannels$, { requireSync: true });
  userChannelAWV = this.channelService.userChannelAWV;

  readonly feedTypeSignal = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map(event => {
        this.payLaterMap.clear();
        return this.getCleanPath(event.urlAfterRedirects);
      })
    ),
    { initialValue: this.getCleanPath(this.router.url) }
  );

  currentFeedPage = linkedSignal({
    source: this.feedTypeSignal,
    computation: () => 0
  });

  feedRequest = linkedSignal<string, FeedRequestState>({
    source: this.feedTypeSignal,
    computation: () => ({ page: 0, cursor: undefined })
  });

  feedResource = resource<Content[], { feedType: string; req: FeedRequestState }>({
      params: () => ({ 
        feedType: this.feedTypeSignal(),
        req: this.feedRequest()
      }),
      loader: async ({ params }) => {
        const { feedType, req } = params;

      const feedData: FeedData = {
        feedType,
        activeDate: req.cursor?.activeDate,
        releaseDate: feedType === 'UpcomingReleases' ? req.cursor?.releaseDate : undefined,
        hypeValue: feedType === 'MostHyped' || feedType === 'UpcomingReleases' || feedType === '' ? req.cursor?.hypeValue : undefined
      };
      return await firstValueFrom(this.contentService.getFeed(feedData));
    }
  });

  feedItems = linkedSignal<Content[] | undefined, Content[]>({
    source: () => this.feedResource.value(),
    computation: (newItems, previous): Content[] => {
      if (!newItems || newItems.length === 0) return previous?.value ?? [];

      untracked(() => {
        if (this.isLoggedIn()) {
          this.checkPayLaterList(newItems.map(item => item.contentId));
        }
      });

      const currentPage = untracked(() => this.feedRequest().page);

      if (currentPage === 0 || !previous?.value || previous.value.length === 0) {
        return newItems;
      }

      return [...previous.value, ...newItems];
    }
  });

  hasMoreFeedPages = computed(() => {
    const items = this.feedResource.value();
    if (!items) return true;
    return items.length >= this.pageSize;
  });


  loadNextPage() {
    if (this.feedResource.isLoading() || !this.hasMoreFeedPages()) return;

    const items = this.feedItems();
    if (!items || items.length === 0) return;

    const lastItem = items[items.length - 1];
    const cursor: CursorState = {
      activeDate: lastItem.activeDate,
      releaseDate: lastItem.releaseDate,
      hypeValue: lastItem.hype
    };

    this.feedRequest.update(req => ({
      page: req.page + 1,
      cursor: cursor
    }));
  }

  @ViewChild('scrollSentinel') scrollSentinel!: ElementRef<HTMLElement>;
  private observer?: IntersectionObserver;

  ngAfterViewInit() {
    this.observer = new IntersectionObserver(
      ([entry]) => entry.isIntersecting && this.loadNextPage(),
      { rootMargin: '250px' }
    );
    this.observer.observe(this.scrollSentinel.nativeElement);
  }

  ngOnDestroy() {
    this.observer?.disconnect();
  }


  getHypeClass(hypeCount: number) {
    if (hypeCount >= this.goldHypeCount) return 'hype-level-5'; // Top Tier (Gold)
    if (hypeCount >= this.cyanHypeCount) return 'hype-level-4';
    if (hypeCount >= this.redHypeCount) return 'hype-level-3';
    if (hypeCount >= this.bronzeHypeCount) return 'hype-level-2';
    return 'hype-level-1';
  } 

  watchTrailer(trailerId: string) {
    window.open(`https://www.youtube.com/watch?v=${trailerId}`, '_blank');
  }
 
  getCost(type: string): number {
    switch (type) {
      case 'Short Film':
        return (this.contentService.shortFilmPrice * this.userChannelAWV());
      case 'Sport':
        return (this.contentService.sportsPrice * this.userChannelAWV());
      case 'Concert':
        return (this.contentService.concertPrice * this.userChannelAWV());
      case 'Movie':
        return (this.contentService.moviePrice * this.userChannelAWV());
      default:
        return 0;
    }
  }

  isSingleBuyer(contentType: string): boolean {
    if (contentType == "Invention" || contentType == "Innovation") {
      return true;
    }
    return false
  }

  navigateToContent(contentType: string): string {
    if (contentType == "Invention" || contentType == "Innovation") {
      return "Auction";
    }
    return "Buy"
  }


  checkPayLaterList(contentIds: string[]) {
    if (!contentIds || contentIds.length === 0) return;

    this.contentService.checkPayLaterList(contentIds).subscribe({
      next: (savedContentIds: string[]) => {
        savedContentIds.forEach(id => this.payLaterMap.set(id, true));
      },
      error: (err) => {
        console.error('Failed to check Pay Later status:', err);
      }
    });
  }

  payLaterText(contentID: string): string {
    if (this.payLaterMap.get(contentID) ?? false) {
      return "Remove From "
    }
    return "Add To "
  }

  togglePayLater(contentId: string) {
    if (!this.isLoggedIn()) {
      this.alertService.addAlert('You must be logged in to Add to Pay Later.', "danger")
      return;
    }
    if (this.payLaterMap.get(contentId) ?? false) {
      this.contentService.removeFromPayLater(contentId).subscribe({
        next: () => { 
          this.payLaterMap.set(contentId, false)
          this.contentService.decrementPayLater()
        },
        error: (error) => {
          this.alertService.addAlert(error, 'danger')
        }
      })
    } else {
      this.contentService.addToPayLater(contentId).subscribe({
        next: () => {
          this.payLaterMap.set(contentId, true)
          this.contentService.incrementPayLater()
          this.loadingPageTransferService.addPayLaterAlert()
        },
        error: (error) => {
          this.alertService.addAlert(error, 'danger')
        }
      })
    }
  }
}
