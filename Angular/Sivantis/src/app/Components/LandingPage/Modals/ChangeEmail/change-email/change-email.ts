import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../../Services/Alert/alert-service';
import { AuthenticationService, AuthenticationResponse } from '../../../../../Services/Authentication/authentication-service';
import { UserService, ChangeEmailRequestPayload } from '../../../../../Services/User/user-service';
import { TwoFactorAuthentication } from '../../../../Modals/TwoFactorAuthentication/two-factor-authentication/two-factor-authentication';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
  selector: 'app-change-email',
  imports: [ReactiveFormsModule],
  templateUrl: './change-email.html',
  styleUrl: './change-email.css',
})
export class ChangeEmail {
  public activeModal = inject(NgbActiveModal);
  private alertService = inject(AlertService);
  private authService = inject(AuthenticationService);
  private userService = inject(UserService);
  private modalService = inject(NgbModal);

  isPhase1 = signal(true);
  currentEmail: String = ''
  newEmailForm: FormGroup = new FormGroup({});
  
  User = toSignal(this.userService.userProfile$, { requireSync: true });

  constructor(){
    this.newEmailForm = new FormGroup({
      newEmail: new FormControl(
        '',
        {
          validators: [Validators.required, Validators.email],
          asyncValidators: [this.authService.validateEmailAvailability()],
          updateOn: 'blur'   
        }
      ),
      currentEmailVerificationCode: new FormControl(
        '',
        {
          validators: [Validators.required, Validators.pattern('^[a-zA-Z0-9]{6}$')],
          updateOn: 'blur'   
        }
      ),
      newEmailVerificationCode: new FormControl(
        '',
        {
          validators: [Validators.required, Validators.pattern('^[a-zA-Z0-9]{6}$')],
          updateOn: 'blur'   
        }
      ),
    });
    this.currentEmail = this.User().email
  }

  back(){
    this.isPhase1.set(true);
  }

  next(){
    const newEmail = this.newEmailForm.get('newEmail')
    if(!newEmail?.invalid){
      this.isPhase1.set(false);
      this.userService.changeEmailInitiation(newEmail?.value).subscribe({
        next: () => {
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {}
      });
    }
  }

  submitNewEmail(){
    const currentEmailVerificationCode = this.newEmailForm.get('currentEmailVerificationCode')
    const newEmailVerificationCode = this.newEmailForm.get('newEmailVerificationCode')
    if(!currentEmailVerificationCode?.invalid && !newEmailVerificationCode?.invalid){

      const changeEmailRequestPayload: ChangeEmailRequestPayload = {
        currentEmailVerificationCode: currentEmailVerificationCode?.value,
        newEmailVerificationCode: newEmailVerificationCode?.value,
        code: ''
      }
      this.userService.changeEmail(changeEmailRequestPayload).subscribe({
        next: (data: AuthenticationResponse) => {
          if(data.mfaEnabled){
            const modalRef = this.modalService.open(TwoFactorAuthentication, { size: 'md', scrollable: true, centered: true , animation: false, })
            modalRef.componentInstance.changeEmailRequestPayload = changeEmailRequestPayload;
            modalRef.result.then(result => {
              if(result === "success"){
                this.alertService.addAlert("Email Successfully Changed", "success")
                this.userService.setEmail(this.newEmailForm.get('newEmail')?.value)
                this.activeModal.close("Email Changed")
              }
            })
          }
          else {
            this.alertService.addAlert("Email Successfully Changed", "success")
            this.userService.setEmail(this.newEmailForm.get('newEmail')?.value)
            this.activeModal.close("Email Changed")
          }
        },
        error: (err) => {
          this.alertService.addAlert(err, "danger")
        },
        complete: () => {}
      });

    }
  }
}
