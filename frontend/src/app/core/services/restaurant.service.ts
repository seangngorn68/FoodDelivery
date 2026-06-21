import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface MenuItem {
  id?: number;
  name: string;
  description?: string;
  price: number;
  imageUrl?: string;
  category?: string;
  isAvailable?: boolean;
}

export interface Restaurant {
  id?: number;
  name: string;
  description?: string;
  address: string;
  phone?: string;
  imageUrl?: string;
  category?: string;
  rating?: number;
  deliveryTimeMinutes?: number;
  deliveryFee?: number;
  isOpen?: boolean;
  ownerId?: string;
  menuItems?: MenuItem[];
  createdAt?: string;
}

export interface ReviewRequest {
  orderId: number;
  rating: number;
  comment?: string;
  customerName?: string;
}

export interface Review {
  id: number;
  restaurantId: number;
  orderId: number;
  customerId: string;
  customerName: string;
  rating: number;
  comment?: string;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class RestaurantService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/api/restaurants`;

  getAll(): Observable<Restaurant[]> {
    return this.http.get<Restaurant[]>(this.base);
  }

  search(name: string): Observable<Restaurant[]> {
    return this.http.get<Restaurant[]>(`${this.base}/search`, { params: { name } });
  }

  getById(id: number): Observable<Restaurant> {
    return this.http.get<Restaurant>(`${this.base}/${id}`);
  }

  create(restaurant: Restaurant): Observable<Restaurant> {
    return this.http.post<Restaurant>(this.base, restaurant);
  }

  update(id: number, restaurant: Restaurant): Observable<Restaurant> {
    return this.http.put<Restaurant>(`${this.base}/${id}`, restaurant);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  getMenu(restaurantId: number): Observable<MenuItem[]> {
    return this.http.get<MenuItem[]>(`${this.base}/${restaurantId}/menu`);
  }

  addMenuItem(restaurantId: number, item: MenuItem): Observable<MenuItem> {
    return this.http.post<MenuItem>(`${this.base}/${restaurantId}/menu`, item);
  }

  updateMenuItem(itemId: number, item: MenuItem): Observable<MenuItem> {
    return this.http.put<MenuItem>(`${this.base}/menu/${itemId}`, item);
  }

  deleteMenuItem(itemId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/menu/${itemId}`);
  }

  getReviews(restaurantId: number): Observable<Review[]> {
    return this.http.get<Review[]>(`${this.base}/${restaurantId}/reviews`);
  }

  addReview(restaurantId: number, req: ReviewRequest): Observable<Review> {
    return this.http.post<Review>(`${this.base}/${restaurantId}/reviews`, req);
  }
}
