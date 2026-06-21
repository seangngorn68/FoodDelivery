import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, ActivatedRoute } from '@angular/router';
import { Subscription } from 'rxjs';
import { OrderService, Order } from '../../core/services/order.service';
import { OrderTrackingService } from '../../core/services/order-tracking.service';
import { ToastService } from '../../core/services/toast.service';
import { NavbarComponent } from '../../shared/navbar/navbar.component';

interface TrackingStep {
  status: string;
  label: string;
  icon: string;
}

@Component({
  selector: 'app-order-confirmation',
  standalone: true,
  imports: [CommonModule, RouterModule, NavbarComponent],
  templateUrl: './order-confirmation.component.html',
  styleUrls: ['./order-confirmation.component.scss']
})
export class OrderConfirmationComponent implements OnInit, OnDestroy {
  private route           = inject(ActivatedRoute);
  private orderService    = inject(OrderService);
  private trackingService = inject(OrderTrackingService);
  private toast           = inject(ToastService);

  order: Order | null = null;
  loading = true;
  error = '';
  currentStatus = '';

  private trackingSub?: Subscription;

  readonly trackingSteps: TrackingStep[] = [
    { status: 'PENDING',            label: 'Order Placed',       icon: '📋' },
    { status: 'PAYMENT_PROCESSING', label: 'Processing Payment', icon: '💳' },
    { status: 'CONFIRMED',          label: 'Confirmed',          icon: '✅' },
    { status: 'PREPARING',          label: 'Preparing',          icon: '🍳' },
    { status: 'OUT_FOR_DELIVERY',   label: 'On the Way',         icon: '🛵' },
    { status: 'DELIVERED',          label: 'Delivered',          icon: '🎉' },
  ];

  readonly failedStatuses = new Set(['PAYMENT_FAILED', 'CANCELLED']);

  readonly statusLabels: Record<string, string> = {
    PENDING:            'Pending',
    PAYMENT_PROCESSING: 'Processing Payment',
    PAYMENT_FAILED:     'Payment Failed',
    CONFIRMED:          'Confirmed',
    PREPARING:          'Preparing',
    OUT_FOR_DELIVERY:   'Out for Delivery',
    DELIVERED:          'Delivered',
    CANCELLED:          'Cancelled',
  };

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.orderService.getById(id).subscribe({
      next: o => {
        this.order = o;
        this.currentStatus = o.status;
        this.loading = false;
        this.startTracking(id);
      },
      error: () => { this.error = 'Order not found.'; this.loading = false; }
    });
  }

  private startTracking(orderId: number): void {
    this.trackingSub = this.trackingService.trackOrder(orderId).subscribe({
      next: update => {
        this.currentStatus = update.status;
        if (this.order) { this.order.status = update.status; }
        this.toastStatus(update.status);
      },
      error: () => { /* WebSocket unavailable — static view still works */ }
    });
  }

  private toastStatus(status: string): void {
    switch (status) {
      case 'CONFIRMED':        this.toast.success('Order confirmed!'); break;
      case 'PREPARING':        this.toast.info('Your order is being prepared...'); break;
      case 'OUT_FOR_DELIVERY': this.toast.info('Your order is on the way!'); break;
      case 'DELIVERED':        this.toast.success('Order delivered — enjoy your meal!', 6000); break;
      case 'PAYMENT_FAILED':   this.toast.error('Payment failed. Please try again.', 6000); break;
      case 'CANCELLED':        this.toast.warning('Order has been cancelled.', 6000); break;
    }
  }

  stepIndex(status: string): number {
    return this.trackingSteps.findIndex(s => s.status === status);
  }

  getStepClass(step: TrackingStep): Record<string, boolean> {
    const current = this.stepIndex(this.currentStatus);
    const idx     = this.stepIndex(step.status);
    const failed  = this.failedStatuses.has(this.currentStatus);
    return {
      'step--done':    !failed && idx < current,
      'step--active':  !failed && idx === current,
      'step--pending': !failed && idx > current,
      'step--failed':  failed && idx >= current,
    };
  }

  get isFailed(): boolean {
    return this.failedStatuses.has(this.currentStatus);
  }

  getStatusLabel(status: string): string {
    return this.statusLabels[status] ?? status;
  }

  ngOnDestroy(): void {
    this.trackingSub?.unsubscribe();
    this.trackingService.disconnect();
  }
}
