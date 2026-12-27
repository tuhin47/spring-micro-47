import { Injectable } from '@angular/core';
import { ApiService } from '@services/api.service';
import { CreateOrderRequest, OrderDetails, OrderSummary, PageResponse } from '@models/order.model';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class OrderApiService {

  constructor(private apiService: ApiService) {
  }

  createOrder(request: CreateOrderRequest): Observable<string> {
    return this.apiService.postText('order', request);
  }

  getOrderDetails(orderId: string): Observable<OrderDetails> {
    return this.apiService.get(`order/${encodeURIComponent(orderId)}`);
  }

  getMyOrders(page = 0, size = 10): Observable<PageResponse<OrderSummary>> {
    return this.apiService.get(`order/my?page=${page}&size=${size}`);
  }
}