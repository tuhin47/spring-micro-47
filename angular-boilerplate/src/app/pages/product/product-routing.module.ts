import {NgModule} from '@angular/core';
import {RouterModule, Routes} from "@angular/router";
import {ProductsComponent} from "./products/products.component";
import { authGuard } from '@helpers/auth.guard';


export const productRoutes: Routes = [
  {
    path: '',
    component: ProductsComponent,
    canActivate: [authGuard],
    data: { roles: ["ROLE_ADMIN"] }
  }
];


@NgModule({
  imports: [RouterModule.forChild(productRoutes)],
  exports: [RouterModule]
})
export class ProductRoutingModule {
}
