import { Component } from '@angular/core';
import { CreateOrderRequest, OrderDetails, PaymentMode } from '@models/order.model';
import { OrderApiService } from '@services/order.service';
import { CartService } from '../services/cart.service';

@Component({
  selector: 'app-checkout',
  templateUrl: './checkout.component.html'
})
export class CheckoutComponent {
  readonly paymentModes: PaymentMode[] = ['CASH', 'PAYPAL', 'DEBIT_CARD', 'CREDIT_CARD', 'APPLE_PAY'];
  paymentMode: PaymentMode = 'CASH';
  isSubmitting = false;
  loadingStatus = false;
  orderId = '';
  orderStatus = '';
  paymentStatus = '';
  serverTotal?: number;
  errorMessage = '';

  constructor(public cartService: CartService, private orderApiService: OrderApiService) {
  }

  placeOrder(): void {
    if (this.isSubmitting || this.cartService.items.length === 0) {
      return;
    }

    this.errorMessage = '';
    this.isSubmitting = true;
    const request: CreateOrderRequest = {
      items: this.cartService.items.map(item => ({ productId: item.productId, quantity: item.quantity })),
      paymentMode: this.paymentMode
    };

    this.orderApiService.createOrder(request).subscribe({
      next: orderId => {
        this.orderId = orderId;
        this.cartService.clear();
        this.isSubmitting = false;
        this.loadingStatus = true;
        this.paymentStatus = 'PROCESSING';
        this.orderApiService.getOrderDetails(orderId).subscribe({
          next: order => this.setOrderResult(order),
          error: () => this.setPendingResult()
        });
      },
      error: error => {
        this.errorMessage = error?.error?.message || 'Could not place your order. Please review your cart and try again.';
        this.isSubmitting = false;
      }
    });
  }

  private setOrderResult(order: OrderDetails): void {
    this.orderStatus = order.orderStatus;
    this.paymentStatus = order.paymentResponse?.paymentStatus || 'PROCESSING';
    this.serverTotal = order.amount;
    this.loadingStatus = false;
  }

  private setPendingResult(): void {
    this.orderStatus = 'CREATED';
    this.paymentStatus = 'PROCESSING';
    this.loadingStatus = false;
  }
}