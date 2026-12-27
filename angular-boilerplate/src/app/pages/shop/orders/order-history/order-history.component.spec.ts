import { CommonModule } from '@angular/common';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { of } from 'rxjs';
import { OrderSummary, PageResponse } from '@models/order.model';
import { OrderApiService } from '@services/order.service';
import { OrderHistoryComponent } from './order-history.component';

describe('OrderHistoryComponent', () => {
  let fixture: ComponentFixture<OrderHistoryComponent>;
  let orderApiService: jasmine.SpyObj<OrderApiService>;

  const page: PageResponse<OrderSummary> = {
    content: [{ id: 'order-1', orderDate: '2026-01-01T00:00:00Z', orderStatus: 'APPROVED', amount: 48, quantity: 2, paymentMode: 'CASH' }],
    number: 0,
    size: 10,
    totalElements: 1,
    totalPages: 1,
    first: true,
    last: true
  };

  beforeEach(async () => {
    orderApiService = jasmine.createSpyObj<OrderApiService>('OrderApiService', ['getMyOrders']);
    orderApiService.getMyOrders.and.returnValue(of(page));

    await TestBed.configureTestingModule({
      declarations: [OrderHistoryComponent],
      imports: [CommonModule, RouterTestingModule],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [{ provide: OrderApiService, useValue: orderApiService }]
    }).compileComponents();

    fixture = TestBed.createComponent(OrderHistoryComponent);
    fixture.detectChanges();
  });

  it('loads and displays the current customer orders', () => {
    expect(orderApiService.getMyOrders).toHaveBeenCalledWith(0, 10);
    expect(fixture.nativeElement.textContent).toContain('order-1');
    expect(fixture.nativeElement.textContent).toContain('APPROVED');
  });

  it('requests the selected history page', () => {
    fixture.componentInstance.totalPages = 3;

    fixture.componentInstance.changePage(1);

    expect(orderApiService.getMyOrders).toHaveBeenCalledWith(1, 10);
  });
});