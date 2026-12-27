import { Component } from '@angular/core';
import { CartService } from '../services/cart.service';

@Component({
  selector: 'app-cart',
  templateUrl: './cart.component.html'
})
export class CartComponent {
  errorMessage = '';

  constructor(public cartService: CartService) {
  }

  updateQuantity(productId: string, quantity: number): void {
    this.errorMessage = this.cartService.setQuantity(productId, Number(quantity))
      ? ''
      : 'Choose a quantity within the available stock.';
  }

  removeProduct(productId: string): void {
    this.cartService.removeProduct(productId);
    this.errorMessage = '';
  }
}