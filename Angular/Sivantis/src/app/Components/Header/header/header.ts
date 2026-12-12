import { Component, computed, effect, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NgbAlert, NgbDropdownModule, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthenticationService } from '../../../Services/Authentication/authentication-service';
import { AlertService } from '../../../Services/Alert/alert-service';
import { toSignal } from '@angular/core/rxjs-interop';
import { UserService } from '../../../Services/User/user-service';
import { Message, MessageService } from '../../../Services/Message/message-service';
import { Login } from '../Modals/login/login';
import { Signup } from '../Modals/signup/signup';
import { environment } from '../../../../Environment/environment';
import { httpResource } from '@angular/common/http';
import { ContentService } from '../../../Services/Content/content-service';

@Component({
  selector: 'app-header',
  imports: [NgbDropdownModule, RouterLink, NgbAlert],
  templateUrl: './header.html',
  styleUrl: './header.css',
})

export class Header{
  private authService = inject(AuthenticationService);
  private modalService = inject(NgbModal)
  private router = inject(Router)
  private userService = inject(UserService)
  private contentService = inject(ContentService)
  private messageService = inject(MessageService)
  public alertService = inject(AlertService)

  calculatedValue = this.calculateValue();
  isLoggedIn = toSignal(this.authService.isLoggedInProfile$, { requireSync: true });
  User = toSignal(this.userService.userProfile$, { requireSync: true });
  payLaterCount = toSignal(this.contentService.payLaterProfile$, { requireSync: true });
  allMessagesRead = toSignal(this.messageService.allRead$, { requireSync: true });

  private unreadResource = httpResource<Message[]>(() => {
    if (!this.isLoggedIn()) {
      return undefined; 
    }
    
    return {
      url: environment.BackendURL + "Message/Unread", 
    };
  });

  unreadMessages = computed(() => {
    if (!this.isLoggedIn()) {
      return []; 
    }
    return this.unreadResource.value() ?? []; 
  });


  

  private handleAllReadReset = effect(() => {
    if (this.allMessagesRead()) {
      this.unreadResource.set([]);
      this.messageService.allMessagesRead(false);
    }
  });

  selectMessage(message: any, event: Event) {
    event.stopPropagation();
    event.preventDefault();
    localStorage.setItem('selectedMessage', JSON.stringify(message));
    this.router.navigate(['Messages']);
  }

  constructor() {
    effect(() => {
    if (this.isLoggedIn()) {
      this.contentService.getPayLaterCount().subscribe({
        next: (count) => {
          this.contentService.setInitialPayLaterCount(count);
        },
        error: (err) => {
          console.error('Failed to fetch pay later count', err);
          this.contentService.setInitialPayLaterCount(0); 
        }
      });
    } else {
      this.contentService.setInitialPayLaterCount(0)
    }
  });

  }

  addSpaceBeforeUppercase(value: string): string {
    return value.replace(/([A-Z])/g, ' $1');
  }

  calculateValue(): number {
    const heightInPixels = window.innerHeight * 0.9; 
    const subtractedValue = heightInPixels - 80; 
    return Math.floor(subtractedValue / 40);
  }

  logOut() {
    this.authService.logOut();
  }

  logIn() {
    this.modalService.open(Login, { size: 'md', scrollable: true, centered: true, animation: false });
  }

  signUp() {
    this.modalService.open(Signup, { size: 'md', scrollable: true, centered: true, animation: false });
  }
}
