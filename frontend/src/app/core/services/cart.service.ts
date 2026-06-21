import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { map } from 'rxjs/operators';

export interface CartItem {
  menuItemId: number;
  menuItemName: string;
  price: number;
  quantity: number;
  restaurantId: number;
  restaurantName: string;
}

export interface Cart {
  items: CartItem[];
  restaurantId: number | null;
  restaurantName: string | null;
}

const CART_KEY = 'fd_cart';

const emptyCart = (): Cart => ({ items: [], restaurantId: null, restaurantName: null });

@Injectable({ providedIn: 'root' })
export class CartService {
  private cartSubject = new BehaviorSubject<Cart>(this.load());

  cart$ = this.cartSubject.asObservable();
  itemCount$ = this.cart$.pipe(map(c => c.items.reduce((sum, i) => sum + i.quantity, 0)));

  private load(): Cart {
    try {
      const raw = localStorage.getItem(CART_KEY);
      return raw ? JSON.parse(raw) : emptyCart();
    } catch {
      return emptyCart();
    }
  }

  private save(cart: Cart): void {
    localStorage.setItem(CART_KEY, JSON.stringify(cart));
    this.cartSubject.next(cart);
  }

  getCart(): Cart {
    return this.cartSubject.getValue();
  }

  // Returns true if added successfully, false if restaurant conflict
  addItem(item: Omit<CartItem, 'quantity'>, quantity = 1): boolean {
    const cart = this.getCart();
    if (cart.restaurantId !== null && cart.restaurantId !== item.restaurantId) {
      return false;
    }
    const existing = cart.items.find(i => i.menuItemId === item.menuItemId);
    let items: CartItem[];
    if (existing) {
      items = cart.items.map(i =>
        i.menuItemId === item.menuItemId ? { ...i, quantity: i.quantity + quantity } : i
      );
    } else {
      items = [...cart.items, { ...item, quantity }];
    }
    this.save({ items, restaurantId: item.restaurantId, restaurantName: item.restaurantName });
    return true;
  }

  removeItem(menuItemId: number): void {
    const cart = this.getCart();
    const items = cart.items.filter(i => i.menuItemId !== menuItemId);
    this.save(items.length === 0 ? emptyCart() : { ...cart, items });
  }

  updateQuantity(menuItemId: number, quantity: number): void {
    if (quantity <= 0) { this.removeItem(menuItemId); return; }
    const cart = this.getCart();
    const items = cart.items.map(i =>
      i.menuItemId === menuItemId ? { ...i, quantity } : i
    );
    this.save({ ...cart, items });
  }

  clearCart(): void {
    this.save(emptyCart());
  }

  getTotal(): number {
    return this.getCart().items.reduce((sum, i) => sum + i.price * i.quantity, 0);
  }
}
