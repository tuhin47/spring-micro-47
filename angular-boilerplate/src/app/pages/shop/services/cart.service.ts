import { Injectable } from '@angular/core';
import { ProductDetails } from '@models/shop-product.model';
import { BehaviorSubject } from 'rxjs';

export interface CartItem {
  productId: string;
  productName: string;
  unitPrice: number;
  quantity: number;
  availableQuantity: number;
}

@Injectable({
  providedIn: 'root'
})
export class CartService {
  private readonly itemsSubject = new BehaviorSubject<CartItem[]>([]);
  readonly items$ = this.itemsSubject.asObservable();

  get items(): readonly CartItem[] {
    return this.itemsSubject.value;
  }

  get itemCount(): number {
    return this.items.reduce((count, item) => count + item.quantity, 0);
  }

  get subtotal(): number {
    return this.items.reduce((total, item) => total + item.unitPrice * item.quantity, 0);
  }

  addProduct(product: ProductDetails): boolean {
    if (product.quantity <= 0 || !Number.isFinite(product.price) || product.price < 0) {
      return false;
    }

    const existing = this.items.find(item => item.productId === product.id);
    if (existing) {
      if (existing.quantity + 1 > product.quantity) {
        return false;
      }
      this.itemsSubject.next(this.items.map(item => item.productId === product.id
        ? { ...item, quantity: item.quantity + 1, unitPrice: product.price, availableQuantity: product.quantity }
        : item));
      return true;
    }

    this.itemsSubject.next([...this.items, {
      productId: product.id,
      productName: product.productName,
      unitPrice: product.price,
      quantity: 1,
      availableQuantity: product.quantity
    }]);
    return true;
  }

  setQuantity(productId: string, quantity: number): boolean {
    const item = this.items.find(current => current.productId === productId);
    if (!item || !Number.isInteger(quantity) || quantity <= 0 || quantity > item.availableQuantity) {
      return false;
    }
    this.itemsSubject.next(this.items.map(current => current.productId === productId ? { ...current, quantity } : current));
    return true;
  }

  removeProduct(productId: string): void {
    this.itemsSubject.next(this.items.filter(item => item.productId !== productId));
  }

  clear(): void {
    this.itemsSubject.next([]);
  }
}