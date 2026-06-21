import { Component, OnInit, OnDestroy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { OrderService, Order } from '../../core/services/order.service';
import { OrderTrackingService } from '../../core/services/order-tracking.service';
import { CartService } from '../../core/services/cart.service';
import { ToastService } from '../../core/services/toast.service';
import { NavbarComponent } from '../../shared/navbar/navbar.component';

const ACTIVE_STATUSES = new Set(['PENDING', 'PAYMENT_PROCESSING', 'CONFIRMED', 'PREPARING', 'OUT_FOR_DELIVERY']);

@Component({
  selector: 'app-my-orders',
  standalone: true,
  imports: [CommonModule, RouterModule, NavbarComponent],
  templateUrl: './my-orders.component.html',
  styleUrls: ['./my-orders.component.scss']
})
export class MyOrdersComponent implements OnInit, OnDestroy {
  private orderService    = inject(OrderService);
  private trackingService = inject(OrderTrackingService);
  private cartService     = inject(CartService);
  private toast           = inject(ToastService);
  private router          = inject(Router);

  orders: Order[] = [];
  loading = true;
  error = '';
  expandedOrderId: number | null = null;

  private trackingSub?: Subscription;

  readonly statusLabel: Record<string, string> = {
    PENDING:            'Pending',
    PAYMENT_PROCESSING: 'Processing Payment',
    PAYMENT_FAILED:     'Payment Failed',
    CONFIRMED:          'Confirmed',
    PREPARING:          'Preparing',
    OUT_FOR_DELIVERY:   'Out for Delivery',
    DELIVERED:          'Delivered',
    CANCELLED:          'Cancelled'
  };

  readonly statusClass: Record<string, string> = {
    PENDING:            'badge--pending',
    PAYMENT_PROCESSING: 'badge--processing',
    PAYMENT_FAILED:     'badge--failed',
    CONFIRMED:          'badge--confirmed',
    PREPARING:          'badge--preparing',
    OUT_FOR_DELIVERY:   'badge--delivery',
    DELIVERED:          'badge--delivered',
    CANCELLED:          'badge--cancelled'
  };

  ngOnInit(): void {
    this.orderService.getMyOrders().subscribe({
      next: orders => {
        this.orders = orders;
        this.loading = false;
        this.startLiveTracking(orders);
      },
      error: () => { this.error = 'Failed to load orders.'; this.loading = false; }
    });
  }

  private startLiveTracking(orders: Order[]): void {
    const activeIds = orders.filter(o => ACTIVE_STATUSES.has(o.status)).map(o => o.id);
    if (activeIds.length === 0) return;

    this.trackingSub = this.trackingService.trackMultiple(activeIds).subscribe({
      next: update => {
        const order = this.orders.find(o => o.id === update.orderId);
        if (order) {
          order.status = update.status;
          this.notifyStatusChange(order.restaurantName, update.status);
        }
      },
      error: () => { /* silent — static status still shown */ }
    });
  }

  private notifyStatusChange(restaurantName: string, status: string): void {
    switch (status) {
      case 'CONFIRMED':        this.toast.success(`${restaurantName}: Order confirmed!`); break;
      case 'PREPARING':        this.toast.info(`${restaurantName}: Preparing your order...`); break;
      case 'OUT_FOR_DELIVERY': this.toast.info(`${restaurantName}: Your order is on the way!`); break;
      case 'DELIVERED':        this.toast.success(`${restaurantName}: Delivered! Enjoy your meal 🎉`, 6000); break;
      case 'PAYMENT_FAILED':   this.toast.error(`${restaurantName}: Payment failed.`, 6000); break;
      case 'CANCELLED':        this.toast.warning(`${restaurantName}: Order cancelled.`, 6000); break;
    }
  }

  toggle(orderId: number): void {
    this.expandedOrderId = this.expandedOrderId === orderId ? null : orderId;
  }

  isExpanded(orderId: number): boolean {
    return this.expandedOrderId === orderId;
  }

  isActive(status: string): boolean {
    return ACTIVE_STATUSES.has(status);
  }

  reorder(order: Order, event: Event): void {
    event.stopPropagation();
    const cart = this.cartService.getCart();
    if (cart.restaurantId !== null && cart.restaurantId !== order.restaurantId) {
      const confirmed = confirm(
        `Your cart has items from "${cart.restaurantName}".\nClear cart and reorder from "${order.restaurantName}"?`
      );
      if (!confirmed) return;
      this.cartService.clearCart();
    }

    for (const item of order.items) {
      this.cartService.addItem({
        menuItemId: item.menuItemId,
        menuItemName: item.menuItemName,
        price: item.unitPrice,
        restaurantId: order.restaurantId,
        restaurantName: order.restaurantName
      }, item.quantity);
    }

    this.toast.success(`${order.items.length} item(s) added to cart!`);
    this.router.navigate(['/cart']);
  }

  ngOnDestroy(): void {
    this.trackingSub?.unsubscribe();
    this.trackingService.disconnectMulti();
  }
}
