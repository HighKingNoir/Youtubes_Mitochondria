import { Component, DestroyRef, inject, OnInit, signal, WritableSignal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { NgbActiveModal, NgbTooltipModule } from '@ng-bootstrap/ng-bootstrap';
import { GoogleAPIService, UserInfo } from '../../../../Services/GoogleApi/google-apiservice';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ContentService, TournamentEntryPayload } from '../../../../Services/Content/content-service';

@Component({
  selector: 'app-submit-to-tourney',
  imports: [ReactiveFormsModule, NgbTooltipModule],
  templateUrl: './submit-to-tourney.html',
  styleUrl: './submit-to-tourney.css',
})
export class SubmitToTourney implements OnInit{
  public activeModal = inject(NgbActiveModal);
  private googleAPIService = inject(GoogleAPIService);  
  public alertService = inject(AlertService);     
  private destroyRef = inject(DestroyRef);
  private contentService = inject(ContentService);

  loading: WritableSignal<string | undefined> = signal(undefined)

  UserInfo?: UserInfo;
  entry = new FormGroup({
    Type: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    Name: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.pattern(/^[A-Za-z]+$/),
      ],
    }),
  });

  currentTitleLength = signal(0);
  showTitleCounter = signal(false);

  constructor() {
    this.googleAPIService.userProfileSubject.subscribe(user => {
      if (user) {
        this.UserInfo = user;
      }
    });
  }


  ngOnInit(): void {
    this.entry.controls.Type.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((typeValue) => {
        if (typeValue === 'Sats') {
          this.entry.controls.Name.setValue('Sats');
        } else if (this.entry.controls.Name.value === 'Sats') {
          this.entry.controls.Name.setValue('');
        }
      });
  }

  submitEntry() {
    if (this.entry.valid) {
      this.loading.set("Loading...")
      const tournamentEntryPayload: TournamentEntryPayload = {
        type: this.entry.get('Type')?.value || '',
        name: this.entry.get('Name')?.value || '',
        youtubeLogo: this.UserInfo?.info.picture || '',
      };
      this.contentService.submitTournamentEntry(tournamentEntryPayload).subscribe({
        next: (tournamentEntry) => {
          this.loading.set(undefined)
          this.contentService.addTournamentEntry(tournamentEntry);
          this.activeModal.close('Entry submitted successfully');
        },
        error: (error) => {
          this.loading.set(undefined)
          this.alertService.addAlert(error, "danger");
        },
        complete: () => {}
      })
    } else {
      this.alertService.addAlert("Entry is invalid", "danger");
    }
  }

  updateTitleCounter() {
    this.showTitleCounter.set(true);
    const maxLength = 20;
    const currentTitleLength = (document.getElementById('name') as HTMLTextAreaElement).value.length;
    this.currentTitleLength.set(Math.min(currentTitleLength, maxLength));
  }

  resizeTitleTextarea(): void {
    const textarea = document.querySelector('textarea');
    if(textarea){
      textarea.style.height = 'auto';  // Reset the height to auto
      textarea.style.height = textarea.scrollHeight + 'px';  // Set the height based on content
    }
  }

  onTitleTextareaKeydown(event: KeyboardEvent) {
    if (event.key === 'Enter') {
      event.preventDefault(); // Prevent creating a new line
    }
  }


}
