import { Injectable, inject, OnDestroy } from '@angular/core';
import { Observable, Subject } from 'rxjs';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { AuthService } from './auth.service';

export interface OrderStatusUpdate {
  orderId: number;
  status: string;
  previousStatus: string;
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class OrderTrackingService implements OnDestroy {
  private auth = inject(AuthService);
  private client: Client | null = null;

  // Shared client used by trackMultiple — keyed by orderId
  private multiClient: Client | null = null;
  private multiSubject: Subject<OrderStatusUpdate> | null = null;
  private multiSubs = new Map<number, StompSubscription>();

  /**
   * Connects to the order WebSocket and emits status updates for a single order.
   * Uses websocket-only transport so a connection failure is detected immediately.
   */
  trackOrder(orderId: number): Observable<OrderStatusUpdate> {
    const subject = new Subject<OrderStatusUpdate>();

    this.client = new Client({
      webSocketFactory: () => new SockJS('/ws', null, { transports: ['websocket'] }),
      connectHeaders: { Authorization: `Bearer ${this.auth.getToken() ?? ''}` },
      reconnectDelay: 0,
      onConnect: () => {
        this.client!.subscribe(`/topic/orders/${orderId}`, (msg: IMessage) => {
          subject.next(JSON.parse(msg.body) as OrderStatusUpdate);
        });
      },
      onDisconnect: () => subject.complete(),
      onStompError: frame => {
        subject.error(new Error(frame.headers['message'] ?? 'WebSocket error'));
      },
      onWebSocketError: () => {
        subject.error(new Error('WebSocket connection failed'));
      }
    });

    this.client.activate();
    return subject.asObservable();
  }

  /**
   * Opens one shared WebSocket and subscribes to multiple order topics.
   * Returns a single observable that emits updates from any of the tracked orders.
   * Call addOrderToTrack / removeOrderFromTrack to change the set at runtime.
   */
  trackMultiple(orderIds: number[]): Observable<OrderStatusUpdate> {
    this.disconnectMulti();

    this.multiSubject = new Subject<OrderStatusUpdate>();
    const subject = this.multiSubject;

    this.multiClient = new Client({
      webSocketFactory: () => new SockJS('/ws', null, { transports: ['websocket'] }),
      connectHeaders: { Authorization: `Bearer ${this.auth.getToken() ?? ''}` },
      reconnectDelay: 5000,
      onConnect: () => {
        for (const id of orderIds) {
          this.subscribeOne(id);
        }
      },
      onStompError: () => { /* silent — page still works with last-known status */ },
      onWebSocketError: () => { /* silent */ }
    });

    this.multiClient.activate();
    return subject.asObservable();
  }

  addOrderToTrack(orderId: number): void {
    if (this.multiClient?.connected && !this.multiSubs.has(orderId)) {
      this.subscribeOne(orderId);
    }
  }

  private subscribeOne(orderId: number): void {
    if (!this.multiClient || this.multiSubs.has(orderId)) return;
    const sub = this.multiClient.subscribe(`/topic/orders/${orderId}`, (msg: IMessage) => {
      this.multiSubject?.next(JSON.parse(msg.body) as OrderStatusUpdate);
    });
    this.multiSubs.set(orderId, sub);
  }

  disconnect(): void {
    this.client?.deactivate();
    this.client = null;
  }

  disconnectMulti(): void {
    this.multiSubs.clear();
    this.multiClient?.deactivate();
    this.multiClient = null;
    this.multiSubject?.complete();
    this.multiSubject = null;
  }

  ngOnDestroy(): void {
    this.disconnect();
    this.disconnectMulti();
  }
}
