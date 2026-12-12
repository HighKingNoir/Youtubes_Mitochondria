import { inject, NgZone, Service } from '@angular/core';
import { BehaviorSubject, Observable } from 'rxjs';
import { environment } from '../../../../Environment/environment';

interface TickerMessage {
  type: string;
  price?: string;
  product_id?: string;
}

@Service()
export class PriceFeedService {
  private zone = inject(NgZone)

  private readonly WS_URL = 'wss://ws-feed.exchange.coinbase.com';
  private socket?: WebSocket;
  private reconnectAttempts = 0;
  private readonly MAX_RECONNECT_DELAY = 30_000;

  private price$ = new BehaviorSubject<number | null>(null);
  private status$ = new BehaviorSubject<'connecting' | 'connected' | 'disconnected'>('disconnected');

  getPrice(): Observable<number | null> {
    return this.price$.asObservable();
  }

  getStatus(): Observable<'connecting' | 'connected' | 'disconnected'> {
    return this.status$.asObservable();
  }

  /** Connect to Coinbase */
  connect(productId: string = 'MANA-USD') {
    if(!environment.production){
      this.price$.next(parseFloat("0.07398098"));
      return;
    }

    if (this.socket) return;

    this.status$.next('connecting');

    this.socket = new WebSocket(this.WS_URL);

    this.socket.onopen = () => {
      this.reconnectAttempts = 0;
      this.status$.next('connected');

      this.socket!.send(JSON.stringify({
        type: 'subscribe',
        product_ids: [productId],
        channels: ['ticker']
      }));
    };

    this.socket.onmessage = (event) => {
      this.zone.run(() => {
        const msg: TickerMessage = JSON.parse(event.data);
        if (msg.type === 'ticker' && msg.price) {
          this.price$.next(parseFloat(msg.price));
        }
      });
    };

    this.socket.onclose = () => {
      this.cleanup();
      this.scheduleReconnect(productId);
    };

    this.socket.onerror = () => {
      this.socket?.close();
    };
  }

  /** Disconnect cleanly */
  disconnect() {
    this.cleanup();
    this.status$.next('disconnected');
  }

  private cleanup() {
    this.socket?.close();
    this.socket = undefined;
  }

  /** Exponential backoff reconnect */
  private scheduleReconnect(productId: string) {
    this.status$.next('disconnected');

    const delay = Math.min(
      1000 * Math.pow(2, this.reconnectAttempts++),
      this.MAX_RECONNECT_DELAY
    );

    setTimeout(() => this.connect(productId), delay);
  }}
