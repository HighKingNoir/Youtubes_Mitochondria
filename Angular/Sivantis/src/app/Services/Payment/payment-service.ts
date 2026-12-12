import { inject, Service } from '@angular/core';
import { environment } from '../../../Environment/environment';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Content } from '../Content/content-service';

export interface PurchasedContent{
    paymentId: string,
    contentId: string,
    buyerId: string,
    manaAmount: number,
    dollarAmount: number,
    refundDate:Date | null;
    paymentDate: string;
    status: string,
    manaToCreator: number;
    transactionHash: string
}

export interface PaymentWithContent extends PurchasedContent {
  contentData: Content;
}

const ATHENA_URL = environment.BackendURL + "Payment" ;

@Service()
export class PaymentService {
    private httpClient = inject(HttpClient);

    deleteBid(
            contentID: string
        ): Observable<any> {
            return this.httpClient.delete(
            `${ATHENA_URL}/Delete/Bid/${contentID}`,
            { responseType: 'text' }
            );
    }

    deletePurchase(
            contentID: string,
            channelId: string
        ): Observable<any> {
            return this.httpClient.delete(
            `${ATHENA_URL}/Delete/Purchase/${contentID}/${channelId}`,
            { responseType: 'text' }
            );
    }

}
