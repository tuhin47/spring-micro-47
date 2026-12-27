import { CommonModule } from '@angular/common';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterTestingModule } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { OrderDetails } from '@models/order.model';
import { ProductDetails } from '@models/shop-product.model';
import { OrderApiService } from '@services/order.service';
import { CartService } from '../services/cart.service';
import { CheckoutComponent } from './checkout.component';

describe('CheckoutComponent', () => {
  let fixture: ComponentFixture<CheckoutComponent>;
  let orderApiService: jasmine.SpyObj<OrderApiService>;
  let cartService: CartService;

  const product: ProductDetails = {
    id: 'p-1',
    productName: 'Canvas bag',
    price: 24,
    discount: 0,
    quantity: 4,
    productType: 'ACCESSORY'
  };

  const orderDetails: OrderDetails = {
    id: 'order-1',
    quantity: 2,
    orderDate: '2026-01-01T00:00:00Z',
    orderStatus: 'APPROVED',
    amount: 48,
    paymentResponse: { paymentStatus: 'COMPLETED', paymentMode: 'DEBIT_CARD', amount: 48 },
    items: [{ productId: 'p-1', productName: 'Canvas bag', quantity: 2, unitPrice: 24, lineTotal: 48 }]
  };

  beforeEach(async () => {
    orderApiService = jasmine.createSpyObj<OrderApiService>('OrderApiService', ['createOrder', 'getOrderDetails']);
    orderApiService.createOrder.and.returnValue(of('order-1'));
    orderApiService.getOrderDetails.and.returnValue(of(orderDetails));

    await TestBed.configureTestingModule({
      declarations: [CheckoutComponent],
      imports: [CommonModule, FormsModule, RouterTestingModule],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        CartService,
        { provide: OrderApiService, useValue: orderApiService }
      ]
    }).compileComponents();

    cartService = TestBed.inject(CartService);
    fixture = TestBed.createComponent(CheckoutComponent);
    fixture.detectChanges();
  });

  it('does not submit an empty cart', () => {
    fixture.componentInstance.placeOrder();

    expect(orderApiService.createOrder).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Your cart is empty');
  });

  it('submits only product IDs, quantities, and the selected payment mode', () => {
    cartService.addProduct(product);
    cartService.setQuantity('p-1', 2);
    fixture.componentInstance.paymentMode = 'DEBIT_CARD';

    fixture.componentInstance.placeOrder();

    expect(orderApiService.createOrder).toHaveBeenCalledWith({
      items: [{ productId: 'p-1', quantity: 2 }],
      paymentMode: 'DEBIT_CARD'
    });
    expect(cartService.items.length).toBe(0);
    expect(fixture.componentInstance.orderStatus).toBe('APPROVED');
    expect(fixture.componentInstance.paymentStatus).toBe('COMPLETED');
    expect(fixture.componentInstance.serverTotal).toBe(48);
  });

  it('keeps the cart and displays validation errors when the order is rejected', () => {
    orderApiService.createOrder.and.returnValue(throwError(() => ({ error: { message: 'Stock changed' } })));
    cartService.addProduct(product);

    fixture.componentInstance.placeOrder();

    expect(cartService.items.length).toBe(1);
    expect(fixture.componentInstance.errorMessage).toBe('Stock changed');
  });
});