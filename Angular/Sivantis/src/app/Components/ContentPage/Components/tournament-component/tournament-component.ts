import { AfterViewInit, Component, effect, ElementRef, inject, OnDestroy, signal, ViewChild } from '@angular/core';
import { SubmitToTourney } from '../../Modals/submit-to-tourney/submit-to-tourney';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { GoogleAPIService } from '../../../../Services/GoogleApi/google-apiservice';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { ContentService, TournamentEntry } from '../../../../Services/Content/content-service';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
  selector: 'app-tournament-component',
  imports: [],
  templateUrl: './tournament-component.html',
  styleUrl: './tournament-component.css',
})
export class TournamentComponent implements AfterViewInit, OnDestroy{
  private readonly googleAPIService = inject(GoogleAPIService);
  public alertService = inject(AlertService);
  private modalService = inject(NgbModal);
  private contentService = inject(ContentService);
  private readonly pageSize = 50; 

  newTournamentEntry = toSignal(this.contentService.newTournamentEntry$);

  private observer?: IntersectionObserver;
  readonly entries = signal<TournamentEntry[]>([]);
  readonly loading = signal(false);
  readonly done = signal(false);

  private createdAt?: string;
  
  @ViewChild('scrollSentinel') scrollSentinel?: ElementRef<HTMLElement>;

  constructor() {
    effect(() => {
      const entry = this.newTournamentEntry();
      if (!entry) {
        return;
      }

      this.entries.update((current) => [entry, ...current]);
    });
  }

  ngAfterViewInit(): void {
    this.setupObserver();
    this.loadNextPage();
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  openPublish(){
    if (!this.googleAPIService.isLoggedIn()) {
      this.alertService.addAlert("Log into Youtube account.", "danger");
      return;
    }
    this.modalService.open(SubmitToTourney, {size: 'md', scrollable: true,centered: true , animation: false})
  }

  private loadNextPage(): void {
    if (this.loading() || this.done()) {
      return;
    }

    this.loading.set(true);
    this.contentService.getUserTournamentEntries(this.createdAt).subscribe({
      next: (newEntries) => {
        if (newEntries.length < this.pageSize) {
          this.done.set(true);
        }
        this.createdAt = newEntries[newEntries.length - 1]?.createdAt;
        this.entries.update(currentEntries => [...currentEntries, ...newEntries]);
        this.loading.set(false);
      },
      error: (err) => {
        this.alertService.addAlert('Failed to load tournament entries. Please try again.', 'danger');
        this.loading.set(false);
      }
    });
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
}
