import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { authGuard } from '@helpers/auth.guard';
import { CartComponent } from './cart/cart.component';
import { CheckoutComponent } from './checkout/checkout.component';
import { OrderDetailComponent } from './orders/order-detail/order-detail.component';
import { OrderHistoryComponent } from './orders/order-history/order-history.component';
import { ProductCatalogComponent } from './product-catalog/product-catalog.component';
import { ProductDetailComponent } from './product-detail/product-detail.component';

export const shopRoutes: Routes = [
  {
    path: 'cart',
    component: CartComponent,
    canActivate: [authGuard],
    data: { roles: ['ROLE_USER'] }
  },
  {
    path: 'checkout',
    component: CheckoutComponent,
    canActivate: [authGuard],
    data: { roles: ['ROLE_USER'] }
  },
  {
    path: 'orders',
    component: OrderHistoryComponent,
    canActivate: [authGuard],
    data: { roles: ['ROLE_USER'] }
  },
  {
    path: 'orders/:id',
    component: OrderDetailComponent,
    canActivate: [authGuard],
    data: { roles: ['ROLE_USER'] }
  },
  {
    path: '',
    component: ProductCatalogComponent,
    canActivate: [authGuard],
    data: { roles: ['ROLE_USER'] }
  },
  {
    path: 'products/:id',
    component: ProductDetailComponent,
    canActivate: [authGuard],
    data: { roles: ['ROLE_USER'] }
  }
];

@NgModule({
  imports: [RouterModule.forChild(shopRoutes)],
  exports: [RouterModule]
})
export class ShopRoutingModule {
}