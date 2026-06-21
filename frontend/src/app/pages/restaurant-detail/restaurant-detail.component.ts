import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule, ActivatedRoute } from '@angular/router';
import { RestaurantService, Restaurant, MenuItem, Review } from '../../core/services/restaurant.service';
import { AuthService } from '../../core/services/auth.service';
import { CartService } from '../../core/services/cart.service';
import { ToastService } from '../../core/services/toast.service';
import { FavoritesService } from '../../core/services/favorites.service';
import { OrderService, Order } from '../../core/services/order.service';
import { NavbarComponent } from '../../shared/navbar/navbar.component';

@Component({
  selector: 'app-restaurant-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, NavbarComponent],
  templateUrl: './restaurant-detail.component.html',
  styleUrls: ['./restaurant-detail.component.scss']
})
export class RestaurantDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private restaurantService = inject(RestaurantService);
  private orderService = inject(OrderService);
  auth = inject(AuthService);
  favorites = inject(FavoritesService);
  private cartService = inject(CartService);
  private toast = inject(ToastService);

  restaurant: Restaurant | null = null;
  menuItems: MenuItem[] = [];
  loading = true;
  error = '';

  // Reviews
  reviews: Review[] = [];
  deliveredOrders: Order[] = [];
  reviewForm = { orderId: 0, rating: 5, comment: '' };
  reviewError = '';
  submittingReview = false;
  showReviewForm = false;

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.restaurantService.getById(id).subscribe({
      next: r => {
        this.restaurant = r;
        this.menuItems = r.menuItems ?? [];
        this.loading = false;
        this.loadReviews(id);
        if (this.auth.isLoggedIn()) this.loadDeliveredOrders(id);
      },
      error: () => { this.error = 'Restaurant not found.'; this.loading = false; }
    });
  }

  private loadReviews(restaurantId: number): void {
    this.restaurantService.getReviews(restaurantId).subscribe({
      next: reviews => this.reviews = reviews,
      error: () => {}
    });
  }

  private loadDeliveredOrders(restaurantId: number): void {
    this.orderService.getMyOrders().subscribe({
      next: orders => {
        const reviewed = new Set(this.reviews.map(r => r.orderId));
        this.deliveredOrders = orders.filter(
          o => o.restaurantId === restaurantId &&
               o.status === 'DELIVERED' &&
               !reviewed.has(o.id)
        );
        if (this.deliveredOrders.length > 0) {
          this.reviewForm.orderId = this.deliveredOrders[0].id;
        }
      },
      error: () => {}
    });
  }

  submitReview(): void {
    if (!this.restaurant?.id) return;
    this.reviewError = '';
    this.submittingReview = true;
    const user = this.auth.getUser();

    this.restaurantService.addReview(this.restaurant.id, {
      orderId: this.reviewForm.orderId,
      rating: this.reviewForm.rating,
      comment: this.reviewForm.comment || undefined,
      customerName: user?.email ?? 'Anonymous'
    }).subscribe({
      next: review => {
        this.reviews = [review, ...this.reviews];
        this.deliveredOrders = this.deliveredOrders.filter(o => o.id !== this.reviewForm.orderId);
        this.showReviewForm = false;
        this.reviewForm = { orderId: this.deliveredOrders[0]?.id ?? 0, rating: 5, comment: '' };
        this.submittingReview = false;
        this.toast.success('Review submitted! Thank you.');
        if (this.restaurant) {
          const avg = this.reviews.reduce((s, r) => s + r.rating, 0) / this.reviews.length;
          this.restaurant.rating = Math.round(avg * 10) / 10;
        }
      },
      error: (err) => {
        this.reviewError = err.error?.message ?? 'Failed to submit review.';
        this.submittingReview = false;
      }
    });
  }

  get canReview(): boolean {
    return this.auth.isLoggedIn() && this.deliveredOrders.length > 0;
  }

  starsArray(n: number): number[] {
    return Array.from({ length: n }, (_, i) => i + 1);
  }

  get isOwner(): boolean {
    return !!this.restaurant && this.auth.getKeycloakId() === this.restaurant.ownerId;
  }

  get menuByCategory(): { category: string; items: MenuItem[] }[] {
    const map = new Map<string, MenuItem[]>();
    for (const item of this.menuItems) {
      const cat = item.category || 'Other';
      if (!map.has(cat)) map.set(cat, []);
      map.get(cat)!.push(item);
    }
    return Array.from(map.entries()).map(([category, items]) => ({ category, items }));
  }

  getCartQty(menuItemId: number): number {
    return this.cartService.getCart().items.find(i => i.menuItemId === menuItemId)?.quantity ?? 0;
  }

  addToCart(item: MenuItem): void {
    if (!item.id || !this.restaurant?.id) return;

    const cartItem = {
      menuItemId: item.id,
      menuItemName: item.name,
      price: item.price,
      restaurantId: this.restaurant.id,
      restaurantName: this.restaurant.name
    };

    const added = this.cartService.addItem(cartItem);
    if (!added) {
      const currentRestaurant = this.cartService.getCart().restaurantName;
      const confirmed = confirm(
        `Your cart has items from "${currentRestaurant}".\nClear cart and add from "${this.restaurant.name}"?`
      );
      if (confirmed) {
        this.cartService.clearCart();
        this.cartService.addItem(cartItem);
        this.toast.success(`${item.name} added to cart!`);
      }
    } else {
      this.toast.success(`${item.name} added to cart!`);
    }
  }

  get isFavorite(): boolean {
    return this.restaurant?.id != null && this.favorites.isFavorite(this.restaurant.id);
  }

  toggleFavorite(): void {
    if (this.restaurant?.id != null) {
      this.favorites.toggle(this.restaurant.id);
      this.toast.info(this.isFavorite ? 'Added to favorites!' : 'Removed from favorites.');
    }
  }

  logout(): void { this.auth.logout(); }
}
