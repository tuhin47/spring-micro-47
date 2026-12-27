import { Component, DestroyRef, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { OrderDetails } from '@models/order.model';
import { OrderApiService } from '@services/order.service';
import { catchError, filter, map, of, switchMap, tap } from 'rxjs';

@Component({
  selector: 'app-order-detail',
  templateUrl: './order-detail.component.html'
})
export class OrderDetailComponent implements OnInit {
  order?: OrderDetails;
  loading = true;
  errorMessage = '';

  constructor(
    private route: ActivatedRoute,
    private orderApiService: OrderApiService,
    private destroyRef: DestroyRef
  ) {
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(
      map(params => params.get('id')),
      filter((orderId): orderId is string => orderId !== null),
      tap(() => {
        this.loading = true;
        this.errorMessage = '';
      }),
      switchMap(orderId => this.orderApiService.getOrderDetails(orderId).pipe(
        map(order => ({ order, failed: false })),
        catchError(() => of({ order: null, failed: true }))
      )),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(({ order, failed }) => {
      this.order = order ?? undefined;
      this.errorMessage = failed ? 'Order not found or you do not have access to it.' : '';
      this.loading = false;
    });
  }
}