import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface OrderItemRequest {
  menuItemId: number;
  menuItemName: string;
  quantity: number;
}

export interface CreateOrderRequest {
  restaurantId: number;
  deliveryAddress: string;
  notes?: string;
  paymentMethod: string;
  items: OrderItemRequest[];
}

export interface OrderItem {
  id: number;
  menuItemId: number;
  menuItemName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

export interface Order {
  id: number;
  customerId: string;
  restaurantId: number;
  restaurantName: string;
  status: string;
  totalAmount: number;
  deliveryAddress: string;
  notes?: string;
  paymentMethod: string;
  items: OrderItem[];
  createdAt: string;
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class OrderService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/api/orders`;

  create(request: CreateOrderRequest): Observable<Order> {
    return this.http.post<Order>(this.base, request);
  }

  getById(orderId: number): Observable<Order> {
    return this.http.get<Order>(`${this.base}/${orderId}`);
  }

  getMyOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.base}/my`);
  }

  getRestaurantOrders(restaurantId: number): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.base}/restaurant/${restaurantId}`);
  }

  updateStatus(orderId: number, status: string): Observable<Order> {
    return this.http.patch<Order>(`${this.base}/${orderId}/status`, null, { params: { status } });
  }
}
