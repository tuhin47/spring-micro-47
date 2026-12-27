import { Component, OnInit } from '@angular/core';
import { OrderSummary, PageResponse } from '@models/order.model';
import { OrderApiService } from '@services/order.service';

@Component({
  selector: 'app-order-history',
  templateUrl: './order-history.component.html'
})
export class OrderHistoryComponent implements OnInit {
  orders: OrderSummary[] = [];
  currentPage = 0;
  pageSize = 10;
  totalPages = 0;
  loading = false;
  errorMessage = '';

  constructor(private orderApiService: OrderApiService) {
  }

  ngOnInit(): void {
    this.loadOrders(0);
  }

  changePage(page: number): void {
    if (page < 0 || page >= this.totalPages || page === this.currentPage) {
      return;
    }
    this.loadOrders(page);
  }

  private loadOrders(page: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.orderApiService.getMyOrders(page, this.pageSize).subscribe({
      next: (response: PageResponse<OrderSummary>) => {
        this.orders = response.content;
        this.currentPage = response.number;
        this.totalPages = response.totalPages;
        this.loading = false;
      },
      error: () => {
        this.orders = [];
        this.totalPages = 0;
        this.errorMessage = 'Could not load your orders. Please try again.';
        this.loading = false;
      }
    });
  }
}