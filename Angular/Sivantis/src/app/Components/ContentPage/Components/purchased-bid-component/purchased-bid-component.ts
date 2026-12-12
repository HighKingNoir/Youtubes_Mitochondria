import { AfterViewInit, Component, computed, ElementRef, inject, linkedSignal, OnDestroy, signal, ViewChild } from '@angular/core';
import { Confirmation, VideoConfirmation } from '../../../Modals/Confirmation/confirmation/confirmation';
import { NgbDropdownModule, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { AuthenticationService } from '../../../../Services/Authentication/authentication-service';
import { Content, ContentService } from '../../../../Services/Content/content-service';
import { PaymentService, PaymentWithContent } from '../../../../Services/Payment/payment-service';
import { environment } from '../../../../../Environment/environment';
import { httpResource } from '@angular/common/http';
import { ReportVideo } from '../../../Modals/ReportVideo/report-video/report-video';
import { manaStringFormatPipe } from '../../../Pipe/manaString.pipe';
import { NgClass } from '@angular/common';
import { FormateDatePipe } from '../../../Pipe/FormateDate.pipe';
import { UserService } from '../../../../Services/User/user-service';
import { toSignal } from '@angular/core/rxjs-interop';

const ATHENA_URL = environment.BackendURL ;

@Component({
  selector: 'app-purchased-bid-component',
  imports: [FormateDatePipe, manaStringFormatPipe, NgClass, NgbDropdownModule],
  templateUrl: './purchased-bid-component.html',
  styleUrl: './purchased-bid-component.css',
})
export class PurchasedBidComponent implements AfterViewInit, OnDestroy{
  private userService = inject(UserService)
  private modalService = inject(NgbModal);
  private paymentService = inject(PaymentService);
  public alertService = inject(AlertService);

  readonly pageSize = 50;
  cursorState = signal<{ paymentDate?: string }>({});

  User = toSignal(this.userService.userProfile$, { requireSync: true });


  bidsResource = httpResource<PaymentWithContent[]>(() => {
    const cursor = this.cursorState();
    const params: Record<string, string> = {};

    if (cursor.paymentDate) {
      params['paymentDate'] = cursor.paymentDate;
    }

    return {
      url: `${ATHENA_URL}Payment/Purchased`,
      params
    };
  });

  purchasedBids = linkedSignal({
    source: () => this.bidsResource.value(),
    computation: (newPage, previous): PaymentWithContent[] => {
      let list = previous?.value ?? [];

      if (newPage && newPage !== previous?.source) {
        list = [...list, ...newPage];
      }

      return list;
    }
  });


  hasMoreContent = computed(() => {
    const items = this.bidsResource.value();
    if (!items) return true; 
    return items.length >= this.pageSize;
  });

  loadNextPage() {
    if (this.bidsResource.isLoading() || !this.hasMoreContent()) return;

    const items = this.purchasedBids();
    if (!items || items.length === 0) return;

    const lastItem = items[items.length - 1];

    if (lastItem.paymentDate) {
      this.cursorState.set({
        paymentDate: lastItem.paymentDate
      });
    }
  }

  @ViewChild('scrollSentinel') scrollSentinel!: ElementRef<HTMLElement>;
  private observer?: IntersectionObserver;

  ngAfterViewInit() {
    this.observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          this.loadNextPage();
        }
      },
      { rootMargin: '225px' } 
    );

    if (this.scrollSentinel?.nativeElement) {
      this.observer.observe(this.scrollSentinel.nativeElement);
    }
  }

  ngOnDestroy() {
    this.observer?.disconnect();
  }

  viewTransactionHash(transactionHash: string) {
    window.open(`https://polygonscan.com/tx/${{transactionHash}}`, '_blank')
  }

  reportVideo(contentID: string){
    const modalRef = this.modalService.open(ReportVideo, { size: 'md', scrollable: true, animation: false, centered: true });
    modalRef.componentInstance.contentID = contentID
  }

  deleteVideo(video: Content){
    const videoConfirmation:VideoConfirmation = {
      contentName: video.contentName,
      description: video.description,
      thumbnail: video.thumbnail,
    }
    const modalRef = this.modalService.open(Confirmation, {size: 'md', scrollable: true,centered: true , animation: false})
    modalRef.componentInstance.message = "Are you sure you want to Delete this video?"
    modalRef.componentInstance.videoConfirmation = videoConfirmation
    modalRef.result.then(result => {
      if(result === 'continue'){
        this.paymentService.deleteBid(video.contentId).subscribe({
          next: () => {
            this.purchasedBids.update((bids) =>
              bids.filter((v) => v.contentData.contentId !== video.contentId)
            );
          },
          error: (error) => {
            this.alertService.addAlert(error, 'danger')
          },
          complete: () => {
            this.alertService.addAlert("Content Deleted", 'success')
          }
        })

      }
    })
  }

  viewPage(contentID:string){
    window.open(`/Auction/${contentID}`, '_blank')
  }

  watchVideo(videoId: string){
    window.open(`https://www.youtube.com/watch?v=${videoId}`, '_blank');
  }

  getContention(video: PaymentWithContent) {
    if(video.contentData.numbBidders >= video.contentData.buyers.length) {
      return "In Contention"
    } else {
      for (let i: number = 0; i < video.contentData.numbBidders; i++) {
          if(video.contentData.buyers[i].buyerId === this.User().userId){
            return "In Contention"
          }
      }
    }
    return "Out of Contention"
  }

  getContentionClass(video: PaymentWithContent) {
    if(video.contentData.numbBidders >= video.contentData.buyers.length) {
      return 'hype-level-5'
    } else {
      for (let i: number = 0; i < video.contentData.numbBidders; i++) {
          if(video.contentData.buyers[i].buyerId === this.User().userId){
            return 'hype-level-5'
          }
      }
    }
    return 'hype-level-2'
  }



  getStatusClass(status: string) {
    switch (status) {
      case 'RefundedPurchase':
        return 'status-grey';
      case 'PendingPurchase':
        return 'status-yellow';
      case 'Purchased':
        return 'status-green';
      case 'PendingRefund':
        return 'status-yellow';
      default:
        return 'status-grey';
    }
  }

  getStatus(status: string) {
    switch (status) {
      case 'RefundedPurchase':
        return 'Refunded';
      case 'PendingPurchase':
        return 'Pending';
      case 'Purchased':
        return 'Purchased';
      case 'PendingRefund':
        return 'Pending Refund';
      default:
        return 'Inactive';
    }
  }

}
