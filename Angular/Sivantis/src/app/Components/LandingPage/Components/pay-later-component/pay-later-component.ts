import { Component, inject, linkedSignal, OnInit, signal } from '@angular/core';
import { environment } from '../../../../../Environment/environment';
import { httpResource } from '@angular/common/http';
import { Content, ContentService } from '../../../../Services/Content/content-service';
import { RouterLink } from '@angular/router';
import { NgClass } from '@angular/common';
import { ChannelService } from '../../../../Services/Channel/channel-service';
import { toSignal } from '@angular/core/rxjs-interop';
import { AlertService } from '../../../../Services/Alert/alert-service';
import { LoadingPageTransferService } from '../../Services/TransferService/loading-page-transfer-service';
import { FormateDatePipe } from '../../../Pipe/FormateDate.pipe';
import { NumberFormatPipe } from '../../../Pipe/number-format.pipe';
import { NgbDropdownModule, NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { firstValueFrom, forkJoin, map } from 'rxjs';
import { BatchResultData, BatchResultModal } from '../../Modals/batch-result-modal/batch-result-modal';
import { Confirmation } from '../../../Modals/Confirmation/confirmation/confirmation';


const ATHENA_URL = environment.BackendURL ;

@Component({
  selector: 'app-pay-later-component',
  imports: [RouterLink, NgClass, FormateDatePipe, NumberFormatPipe, NgbDropdownModule],
  templateUrl: './pay-later-component.html',
  styleUrl: './pay-later-component.css',
})
export class PayLaterComponent {
  private channelService = inject(ChannelService)
  private alertService = inject(AlertService)
  private contentService = inject(ContentService)
  private modalService = inject(NgbModal)

  userChannel = toSignal(this.channelService.userChannels$, { requireSync: true });
  userChannelAWV = this.channelService.userChannelAWV;
  isLoading = signal(false)

  isPurchase = signal(true);

  private goldHypeCount = this.channelService.goldHypeCount;
  private cyanHypeCount = this.channelService.cyanHypeCount;
  private redHypeCount = this.channelService.redHypeCount;
  private bronzeHypeCount = this.channelService.bronzeHypeCount; 

  cartResource = httpResource<Content[]>(() => {

    return {
      url: `${ATHENA_URL}Content/PayLater`,
    };
  });

  cart = linkedSignal({
    source: () => this.cartResource.value(),
    computation: (newPage, previous): Content[] => {
      let list = previous?.value ?? [];

      if (newPage && newPage !== previous?.source) {
        list = [...list, ...newPage];
      }

      return list;
    }
  });

  isAuction(contentType:string):boolean{
    return contentType === "Invention" || contentType === "Innovation";
  }

  watchTrailer(trailerId: string) {
    window.open(`https://www.youtube.com/watch?v=${trailerId}`, '_blank');
  }

  removePayLater(contentId: string) {
    this.contentService.removeFromPayLater(contentId).subscribe({
      next: () => { 
        this.contentService.decrementPayLater()
        this.cart.update(currentList => 
          currentList.filter(item => item.contentId !== contentId) 
        );
      },
      error: (error) => {
        this.alertService.addAlert(error, 'danger')
      }
    })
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

    getHypeClass(hypeCount: number) {
      if (hypeCount >= this.goldHypeCount) return 'hype-level-5'; // Top Tier (Gold)
      if (hypeCount >= this.cyanHypeCount) return 'hype-level-4';
      if (hypeCount >= this.redHypeCount) return 'hype-level-3';
      if (hypeCount >= this.bronzeHypeCount) return 'hype-level-2';
    return 'hype-level-1';
  } 

async batchBuy() {
  if (this.isLoading()) {
    this.alertService.addAlert("Login to Buy All", 'danger');
    return;
  }
  if (this.userChannel().length == 0) {
    this.alertService.addAlert("Create A Channel to Buy All", 'danger');
    return;
  }

  if (this.userChannel()[0].channelStatus != "Approved") {
    this.alertService.addAlert("Channel must be approved to Buy All", 'danger');
    return;
  }  
  
  const cartItems = this.cart() ?? [];
  if (cartItems.length === 0) return;

  const nonAuctionItems = cartItems.filter(
    item => !this.isAuction(item.contentType)
  );

  const modalRef = this.modalService.open(Confirmation, { size: 'md', scrollable: true, centered: true, animation: false, })
  modalRef.componentInstance.message = "Are you sure you want to purchases all these Videos?"
  modalRef.componentInstance.nonAuctionItems = nonAuctionItems

  try {
    const result = await modalRef.result;
    
    if (result !== 'continue') {
      return;
    }
  } catch (dismissReason) {
    return;
  }

  this.isLoading.set(true);
  
  const chunkSize = 50;
  let combinedResult: Record<string, string> = {};

  try {
    // Process chunks sequentially one by one
    for (let i = 0; i < nonAuctionItems.length; i += chunkSize) {
      const subArrayIds: string[] = nonAuctionItems
        .slice(i, i + chunkSize)
        .map(item => item.contentId);
      
      // Await each request so the backend balance updates accurately before the next batch
      const res = await firstValueFrom(this.channelService.batchPurchase(subArrayIds));
      combinedResult = { ...combinedResult, ...res };
    }

    let successCount = 0;
    let failCount = 0;
    const failureBreakdown: Record<string, number> = {};
    const detailedFailures: { contentId: string; reason: string }[] = [];

    // Process cart items against the unified backend results
    this.cart.update(currentCart =>
      currentCart.filter(item => {
        if (nonAuctionItems.some(ni => ni.contentId === item.contentId)) {
          const errorReason = combinedResult[item.contentId];
          
          if (!errorReason) {
            successCount++;
            return false; // Remove successful item from cart
          } else {
            failCount++;
            failureBreakdown[errorReason] = (failureBreakdown[errorReason] || 0) + 1;
            detailedFailures.push({ contentId: item.contentId, reason: errorReason });
            return true; // Keep failed item in cart
          }
        }
        return true;
      })
    );

    const batchResult: BatchResultData = {
      successCount: successCount,
      failCount: failCount,
      failureBreakdown: failureBreakdown,
      detailedFailures: detailedFailures
    }

    this.contentService.subtractFromCart(successCount)
    const modalBatchRef = this.modalService.open(BatchResultModal, { size: 'md', scrollable: true, centered: true, animation: false, })
    modalBatchRef.componentInstance.data = batchResult


  } catch (err) {
    console.error('Batch purchase failed', err);
    this.alertService.addAlert("An error occurred during batch purchase", 'danger');
  } finally {
    this.isLoading.set(false);
  }
}



}
