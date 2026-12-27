import { CommonModule } from '@angular/common';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { of } from 'rxjs';
import { OrderDetails } from '@models/order.model';
import { OrderApiService } from '@services/order.service';
import { OrderDetailComponent } from './order-detail.component';

describe('OrderDetailComponent', () => {
  let fixture: ComponentFixture<OrderDetailComponent>;
  let orderApiService: jasmine.SpyObj<OrderApiService>;

  const order: OrderDetails = {
    id: 'order-1',
    quantity: 2,
    orderDate: '2026-01-01T00:00:00Z',
    orderStatus: 'APPROVED',
    amount: 48,
    paymentResponse: { paymentStatus: 'COMPLETED', paymentMode: 'CASH', amount: 48 },
    items: [{ productId: 'p-1', productName: 'Canvas bag', quantity: 2, unitPrice: 24, lineTotal: 48 }]
  };

  beforeEach(async () => {
    orderApiService = jasmine.createSpyObj<OrderApiService>('OrderApiService', ['getOrderDetails']);
    orderApiService.getOrderDetails.and.returnValue(of(order));

    await TestBed.configureTestingModule({
      declarations: [OrderDetailComponent],
      imports: [CommonModule, RouterTestingModule],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ id: 'order-1' })) } },
        { provide: OrderApiService, useValue: orderApiService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(OrderDetailComponent);
    fixture.detectChanges();
  });

  it('loads order details and renders purchased lines and payment state', () => {
    expect(orderApiService.getOrderDetails).toHaveBeenCalledWith('order-1');
    expect(fixture.nativeElement.textContent).toContain('Canvas bag');
    expect(fixture.nativeElement.textContent).toContain('COMPLETED');
  });
});