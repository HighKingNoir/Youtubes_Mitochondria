import { Component, inject, Input } from '@angular/core';
import { releaseDateInfo, UploadVideoInfoService } from '../../../../../Services/UploadVideoInfo/upload-video-info-service';
import { NgbActiveModal, NgbDatepickerModule, NgbDateStruct } from '@ng-bootstrap/ng-bootstrap';
import { Content, ContentService } from '../../../../../Services/Content/content-service';
import { ReactiveFormsModule, FormGroup, FormControl, Validators, ValidatorFn, AbstractControl, ValidationErrors, FormBuilder } from '@angular/forms';

@Component({
  selector: 'app-reactivate-video',
  imports: [ReactiveFormsModule, NgbDatepickerModule,],
  templateUrl: './reactivate-video.html',
  styleUrl: './reactivate-video.css',
})
export class ReactivateVideo {
  private videoInfo = inject(UploadVideoInfoService);
  public activeModal = inject(NgbActiveModal);
  private formBuilder = inject(FormBuilder);
  private contentService = inject(ContentService);

  releaseDateMin: NgbDateStruct;
  maxBuyers: number;
  StageOneForm: FormGroup;

  constructor(){
    const twoDaysFromToday = new Date();
    twoDaysFromToday.setDate(twoDaysFromToday.getDate() + 2); // 2 days ahead
    this.maxBuyers = this.contentService.maxNumberOfBuyers
    this.StageOneForm = this.formBuilder.group({
      ReleaseDate: new FormControl('', [Validators.required, this.minDateValidator(twoDaysFromToday)]), // Remove square brackets
      NumBidders: new FormControl('', [Validators.required]), // Remove square brackets
      StartingCost: new FormControl('', [Validators.required]), // Remove square brackets
    });


    this.releaseDateMin = {
      year: twoDaysFromToday.getFullYear(),
      month: twoDaysFromToday.getMonth() + 1,
      day: twoDaysFromToday.getDate()
    };

  }

  minDateValidator(minDate: Date): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const selectedDate = control.value;
  
      if (selectedDate < minDate) {
        return { minDate: true }; // Validation failed
      }
      return null; // Validation passed
    };
  }

  markDisabled = (date: NgbDateStruct) => {
    const today = new Date();
    today.setDate(today.getDate() + 2); // 2 days ahead
  
    const current = new Date(date.year, date.month - 1, date.day);
    return current < today;
  };
   

  @Input() video!: Content;


  isStageOneFormValid(): boolean {
      if(this.isAuction(this.video.contentType)){
        return this.StageOneForm.valid;
      }
      else{
        if(this.StageOneForm.get("ReleaseDate")?.value ){
          return this.StageOneForm.get("ReleaseDate")!.valid 
        }
      }

    return false
  }

  submitRereleaseInfo() {
    const rerelease: Rerelease =  { 
      numbBidders: 0,
      startingCost: 0,
      releaseDate: this.StageOneForm.get("ReleaseDate")?.value,      
    }
    if(this.isAuction(this.video.contentType)){
      rerelease.numbBidders = this.StageOneForm.get("NumBidders")?.value;
      rerelease.startingCost = this.StageOneForm.get("StartingCost")?.value;
    }
    this.videoInfo.setRereleaseInfo(rerelease);
    this.activeModal.close('continue')
  }


  isAuction(videoType:string): boolean{
    return videoType == "Invention" || videoType == "Innovation"
  }
}

export interface Rerelease{
    releaseDate: releaseDateInfo;
    numbBidders: number;
    startingCost: number;
}
