import { Component, DestroyRef, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ProductDetails } from '@models/shop-product.model';
import { ProductService } from '@services/product.service';
import { CartService } from '../services/cart.service';
import { catchError, filter, map, of, switchMap, tap } from 'rxjs';

@Component({
  selector: 'app-product-detail',
  templateUrl: './product-detail.component.html'
})
export class ProductDetailComponent implements OnInit {
  product?: ProductDetails;
  loading = true;
  errorMessage = '';
  cartMessage = '';

  constructor(
    private route: ActivatedRoute,
    private productService: ProductService,
    private cartService: CartService,
    private destroyRef: DestroyRef
  ) {
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(
      map(params => params.get('id')),
      filter((productId): productId is string => productId !== null),
      tap(() => {
        this.loading = true;
        this.errorMessage = '';
      }),
      switchMap(productId => this.productService.getProductById(productId).pipe(
        map(product => ({ product, failed: false })),
        catchError(() => of({ product: null, failed: true }))
      )),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(({ product, failed }) => {
      this.product = product ?? undefined;
      this.errorMessage = failed ? 'Could not load this product. Please try again.' : '';
      this.loading = false;
    });
  }

  addToCart(): void {
    if (!this.product) {
      return;
    }
    this.cartMessage = this.cartService.addProduct(this.product)
      ? 'Added to your cart.'
      : 'This quantity is not available.';
  }
}