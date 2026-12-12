import { Component, inject, Input, OnDestroy, OnInit } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { Subject } from 'rxjs';
import { PriceFeedService } from '../../../../Services/Blockchain/PriceFeed/price-feed-service';

@Component({
  selector: 'app-refund-content',
  imports: [],
  templateUrl: './refund-content.html',
  styleUrl: './refund-content.css',
})
export class RefundContent implements OnInit, OnDestroy{

    public activeModal = inject(NgbActiveModal);
    private priceFeed = inject(PriceFeedService);

  @Input() refundManaAmount!: number;

  refundAmount  = ''

  private MANA_PRICE = toSignal(this.priceFeed.getPrice(),{ initialValue: 0 });
  private refundAmountSubject = new Subject<string>
  refundAmountInfo$ = this.refundAmountSubject.asObservable();
  
  ngOnInit(): void {
    this.priceFeed.connect();
    this.refundAmountInfo$.subscribe(refundAmount =>{
      this.refundAmount = refundAmount
    })
  }

  ngOnDestroy(): void {
    this.priceFeed.disconnect();
    this.refundAmountSubject.unsubscribe()
  }

  getRefundAmount():string{
    const refundAmount = this.refundManaAmount * (this.MANA_PRICE() ?? 0) * .9
    return (refundAmount).toFixed(2)
  }
}
