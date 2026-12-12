import { AfterViewInit, Component, ElementRef, inject, OnDestroy, signal, ViewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ContentService, TournamentEntry } from '../../../../Services/Content/content-service';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { toSignal } from '@angular/core/rxjs-interop';
import { AlertService } from '../../../../Services/Alert/alert-service';

@Component({
  selector: 'app-tournament-feed',
  imports: [RouterLink],
  templateUrl: './tournament-feed.html',
  styleUrl: './tournament-feed.css',
})
export class TournamentFeed implements AfterViewInit, OnDestroy{
  private authService = inject(AuthenticationService);
  private contentService = inject(ContentService);
  private alertService = inject(AlertService);
  private readonly pageSize = 50; 

  likedMap = signal(new Map<string, boolean>());

  @ViewChild('scrollSentinel') scrollSentinel?: ElementRef<HTMLElement>;

  private observer?: IntersectionObserver;
  readonly entries = signal<TournamentEntry[]>([]);
  readonly loading = signal(false);
  readonly done = signal(false);

  private seed = this.createSeed();
  private page = 0;

  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });

  ngAfterViewInit(): void {
    this.setupObserver();
    this.loadNextPage();
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  toggleLike(entry: TournamentEntry): void {
    if (!this.isLoggedIn()) {
      this.alertService.addAlert('You must be logged in to like a tournament entry.', 'danger');
      return;
    }
    const id = entry.tournamentEntryId;
    const isLiked = this.likedMap().get(id) ?? false;
    this.setLiked(id, !isLiked); // optimistic update

    this.contentService.toggleLike(id).subscribe({
      next: (liked: boolean) => this.setLiked(id, liked),
      error: () => {
        this.alertService.addAlert('Failed to like Tournament Entry', 'danger');
        this.setLiked(id, isLiked); // roll back
      }
    });
  }

  private loadNextPage(): void {
    if (this.loading() || this.done()) {
      return;
    }

    this.loading.set(true);
    this.contentService.getTournamentFeed(this.seed, this.page, this.pageSize).subscribe({
      next: (newEntries) => {
        if (newEntries.length < this.pageSize) {
          this.done.set(true);
        }
        if(this.isLoggedIn()){
          this.checkLikedList(newEntries.map(item => item.tournamentEntryId));
        }
        this.entries.update(currentEntries => [...currentEntries, ...newEntries]);
        this.page++;
        this.loading.set(false);
      },
      error: (err) => {
        this.alertService.addAlert('Failed to load tournament entries. Please try again.', 'danger');
        this.loading.set(false);
      }
    });
  }

  checkLikedList(tournamentEntryIds: string[]) {
    if (!tournamentEntryIds || tournamentEntryIds.length === 0) return;

    this.contentService.checkTournamentLikes(tournamentEntryIds).subscribe({
      next: (liked: string[]) => {
        // one update for the whole batch instead of one per id
        this.likedMap.update(prev => {
          const next = new Map(prev);
          liked.forEach(id => next.set(id, true));
          return next;
        });
      },
      error: (err) => console.error('Failed to check Liked Tournament Entries:', err)
    });
  }

  private setLiked(id: string, liked: boolean): void {
    this.likedMap.update(prev => new Map(prev).set(id, liked));
  }

  private setupObserver(): void {
    this.observer?.disconnect();
    const target = this.scrollSentinel?.nativeElement;
    if (!target) {
      return;
    }

    this.observer = new IntersectionObserver(
      ([entry]) => {
        if (entry?.isIntersecting) {
          this.loadNextPage();
        }
      },
      { rootMargin: '250px' }
    );

    this.observer.observe(target);
  }

  private createSeed(): string {
    return `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  }
}
