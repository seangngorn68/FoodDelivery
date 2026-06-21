import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { RestaurantService, Restaurant, MenuItem } from '../../core/services/restaurant.service';
import { AuthService } from '../../core/services/auth.service';
import { OrderService, Order } from '../../core/services/order.service';
import { ToastService } from '../../core/services/toast.service';
import { NavbarComponent } from '../../shared/navbar/navbar.component';

@Component({
  selector: 'app-my-restaurant',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule, NavbarComponent],
  templateUrl: './my-restaurant.component.html',
  styleUrls: ['./my-restaurant.component.scss']
})
export class MyRestaurantComponent implements OnInit {
  private restaurantService = inject(RestaurantService);
  authService = inject(AuthService);
  private orderService = inject(OrderService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);

  restaurant: Restaurant | null = null;
  loading = true;
  saving = false;
  error = '';
  success = '';

  activeTab: 'restaurant' | 'menu' | 'orders' = 'restaurant';

  showMenuForm = false;
  menuItems: MenuItem[] = [];

  orders: Order[] = [];
  ordersLoading = false;
  updatingOrderId: number | null = null;

  readonly statusLabel: Record<string, string> = {
    PENDING:            'Pending',
    PAYMENT_PROCESSING: 'Processing Payment',
    PAYMENT_FAILED:     'Payment Failed',
    CONFIRMED:          'Confirmed ✓',
    PREPARING:          'Preparing 🍳',
    OUT_FOR_DELIVERY:   'Out for Delivery 🚴',
    DELIVERED:          'Delivered ✅',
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

  readonly nextStatus: Record<string, string> = {
    CONFIRMED:        'PREPARING',
    PREPARING:        'OUT_FOR_DELIVERY',
    OUT_FOR_DELIVERY: 'DELIVERED'
  };

  readonly nextStatusLabel: Record<string, string> = {
    CONFIRMED:        'Start Preparing',
    PREPARING:        'Out for Delivery',
    OUT_FOR_DELIVERY: 'Mark Delivered'
  };

  restaurantForm = this.fb.group({
    name:                ['', Validators.required],
    description:         [''],
    address:             ['', Validators.required],
    phone:               [''],
    category:            [''],
    deliveryTimeMinutes: [30],
    deliveryFee:         [2.50],
    isOpen:              [true]
  });

  menuForm = this.fb.group({
    name:        ['', Validators.required],
    description: [''],
    price:       [0, [Validators.required, Validators.min(0)]],
    category:    [''],
    isAvailable: [true]
  });

  ngOnInit(): void {
    this.loadRestaurant();
  }

  setTab(tab: 'restaurant' | 'menu' | 'orders'): void {
    this.activeTab = tab;
    if (tab === 'orders' && this.restaurant?.id && this.orders.length === 0) {
      this.loadOrders();
    }
  }

  loadRestaurant(): void {
    this.loading = true;
    this.restaurantService.getAll().subscribe({
      next: list => {
        const keycloakId = this.authService.getKeycloakId();
        this.restaurant = list.find(r => r.ownerId === keycloakId) ?? null;
        if (this.restaurant) {
          this.restaurantForm.patchValue(this.restaurant as any);
          this.menuItems = this.restaurant.menuItems ?? [];
        }
        this.loading = false;
      },
      error: () => { this.error = 'Failed to load data.'; this.loading = false; }
    });
  }

  loadOrders(): void {
    if (!this.restaurant?.id) return;
    this.ordersLoading = true;
    this.orderService.getRestaurantOrders(this.restaurant.id).subscribe({
      next: orders => { this.orders = orders; this.ordersLoading = false; },
      error: () => { this.ordersLoading = false; }
    });
  }

  advanceStatus(order: Order): void {
    const next = this.nextStatus[order.status];
    if (!next) return;
    this.updatingOrderId = order.id;
    this.orderService.updateStatus(order.id, next).subscribe({
      next: updated => {
        this.orders = this.orders.map(o => o.id === updated.id ? updated : o);
        this.updatingOrderId = null;
        this.toast.success(`Order #${updated.id} → ${this.statusLabel[updated.status] ?? updated.status}`);
      },
      error: () => {
        this.updatingOrderId = null;
        this.toast.error('Failed to update order status.');
      }
    });
  }

  hasNextStatus(status: string): boolean {
    return !!this.nextStatus[status];
  }

  activeOrders(): Order[] {
    return this.orders.filter(o =>
      !['DELIVERED', 'CANCELLED', 'PAYMENT_FAILED'].includes(o.status)
    );
  }

  completedOrders(): Order[] {
    return this.orders.filter(o =>
      ['DELIVERED', 'CANCELLED', 'PAYMENT_FAILED'].includes(o.status)
    );
  }

  saveRestaurant(): void {
    if (this.restaurantForm.invalid) return;
    this.saving = true;
    this.error = '';
    this.success = '';
    const data = this.restaurantForm.value as Restaurant;

    const op = this.restaurant?.id
      ? this.restaurantService.update(this.restaurant.id, data)
      : this.restaurantService.create(data);

    op.subscribe({
      next: r => {
        this.restaurant = r;
        this.success = 'Restaurant saved!';
        this.saving = false;
        this.toast.success('Restaurant saved!');
      },
      error: err => {
        this.error = err.error?.message || 'Failed to save restaurant.';
        this.saving = false;
        this.toast.error(this.error);
      }
    });
  }

  addMenuItem(): void {
    if (this.menuForm.invalid || !this.restaurant?.id) return;
    this.restaurantService.addMenuItem(this.restaurant.id, this.menuForm.value as MenuItem).subscribe({
      next: item => {
        this.menuItems = [...this.menuItems, item];
        this.menuForm.reset({ isAvailable: true });
        this.showMenuForm = false;
        this.toast.success(`"${item.name}" added to menu.`);
      },
      error: err => {
        this.error = err.error?.message || 'Failed to add item.';
        this.toast.error(this.error);
      }
    });
  }

  removeMenuItem(itemId: number): void {
    this.restaurantService.deleteMenuItem(itemId).subscribe({
      next: () => {
        this.menuItems = this.menuItems.filter(i => i.id !== itemId);
        this.toast.info('Menu item removed.');
      },
      error: () => {
        this.error = 'Failed to delete item.';
        this.toast.error('Failed to delete item.');
      }
    });
  }

  logout(): void { this.authService.logout(); }
}
