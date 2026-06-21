import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { Subscription } from 'rxjs';
import { timeout, TimeoutError } from 'rxjs';
import { CartService } from '../../core/services/cart.service';
import { OrderService } from '../../core/services/order.service';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { NavbarComponent } from '../../shared/navbar/navbar.component';

@Component({
  selector: 'app-checkout',
  standalone: true,
  imports: [CommonModule, RouterModule, ReactiveFormsModule, NavbarComponent],
  templateUrl: './checkout.component.html',
  styleUrls: ['./checkout.component.scss']
})
export class CheckoutComponent implements OnInit, OnDestroy {
  private cartService = inject(CartService);
  private orderService = inject(OrderService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);
  private router = inject(Router);

  cart = this.cartService.getCart();
  total = this.cartService.getTotal();
  loading = false;
  error = '';

  private orderSub?: Subscription;

  form = this.fb.group({
    deliveryAddress: ['', Validators.required],
    notes: [''],
    paymentMethod: ['ABA', Validators.required]
  });

  paymentMethods = [
    { value: 'ABA', label: 'ABA Pay', icon: '🏦' },
    { value: 'WING', label: 'Wing Pay', icon: '💳' },
    { value: 'CASH', label: 'Cash on Delivery', icon: '💵' }
  ];

  ngOnInit(): void {
    if (!this.auth.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    if (this.cart.items.length === 0) {
      this.router.navigate(['/cart']);
    }
  }

  submit(): void {
    if (this.form.invalid || this.cart.items.length === 0) return;
    this.loading = true;
    this.error = '';

    const { deliveryAddress, notes, paymentMethod } = this.form.value;

    this.orderSub = this.orderService.create({
      restaurantId: this.cart.restaurantId!,
      deliveryAddress: deliveryAddress!,
      notes: notes || undefined,
      paymentMethod: paymentMethod!,
      items: this.cart.items.map(i => ({
        menuItemId: i.menuItemId,
        menuItemName: i.menuItemName,
        quantity: i.quantity
      }))
    }).pipe(
      timeout(30_000)
    ).subscribe({
      next: order => {
        this.loading = false;
        this.cartService.clearCart();
        this.toast.success('Order placed! Taking you to tracking...', 3000);
        this.router.navigate(['/order-confirmation', order.id]);
      },
      error: err => {
        const msg = err instanceof TimeoutError
          ? 'Request timed out. Please check your connection and try again.'
          : (err.error?.message ?? 'Failed to place order. Please try again.');
        this.error = msg;
        this.toast.error(msg, 6000);
        this.loading = false;
      }
    });
  }

  ngOnDestroy(): void {
    this.orderSub?.unsubscribe();
  }
}
