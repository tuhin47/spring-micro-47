import { CommonModule } from '@angular/common';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { of } from 'rxjs';
import { ProductDetails } from '@models/shop-product.model';
import { ProductService } from '@services/product.service';
import { ProductDetailComponent } from './product-detail.component';
import { CartService } from '../services/cart.service';

describe('ProductDetailComponent', () => {
  let fixture: ComponentFixture<ProductDetailComponent>;
  let productService: jasmine.SpyObj<ProductService>;
  let cartService: jasmine.SpyObj<CartService>;

  const product: ProductDetails = {
    id: 'p-1',
    productName: 'Canvas bag',
    price: 24,
    discount: 5,
    quantity: 5,
    productType: 'ACCESSORY'
  };

  beforeEach(async () => {
    productService = jasmine.createSpyObj<ProductService>('ProductService', ['getProductById']);
    productService.getProductById.and.returnValue(of(product));
    cartService = jasmine.createSpyObj<CartService>('CartService', ['addProduct']);
    cartService.addProduct.and.returnValue(true);

    await TestBed.configureTestingModule({
      declarations: [ProductDetailComponent],
      imports: [CommonModule, RouterTestingModule],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ id: 'p-1' })) } },
        { provide: ProductService, useValue: productService },
        { provide: CartService, useValue: cartService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ProductDetailComponent);
    fixture.detectChanges();
  });

  it('loads and renders the requested product details', () => {
    expect(productService.getProductById).toHaveBeenCalledWith('p-1');
    expect(fixture.nativeElement.textContent).toContain('Canvas bag');
    expect(fixture.nativeElement.textContent).toContain('ACCESSORY');
  });
});