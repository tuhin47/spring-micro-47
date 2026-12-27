import { CommonModule } from '@angular/common';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterTestingModule } from '@angular/router/testing';
import { of } from 'rxjs';
import { ProductPage, ProductSummary } from '@models/shop-product.model';
import { ProductService } from '@services/product.service';
import { ProductCatalogComponent } from './product-catalog.component';

describe('ProductCatalogComponent', () => {
  let fixture: ComponentFixture<ProductCatalogComponent>;
  let productService: jasmine.SpyObj<ProductService>;

  const page: ProductPage<ProductSummary> = {
    content: [{ productId: 'p-1', productName: 'Canvas bag', price: 24, quantity: 5 }],
    number: 0,
    size: 12,
    totalElements: 1,
    totalPages: 1,
    first: true,
    last: true
  };

  beforeEach(async () => {
    productService = jasmine.createSpyObj<ProductService>('ProductService', ['searchProducts']);
    productService.searchProducts.and.returnValue(of(page));

    await TestBed.configureTestingModule({
      declarations: [ProductCatalogComponent],
      imports: [CommonModule, FormsModule, RouterTestingModule],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [{ provide: ProductService, useValue: productService }]
    }).compileComponents();

    fixture = TestBed.createComponent(ProductCatalogComponent);
    fixture.detectChanges();
  });

  it('loads and displays products from the catalog page', () => {
    expect(productService.searchProducts).toHaveBeenCalledWith('', 0, 12);
    expect(fixture.nativeElement.textContent).toContain('Canvas bag');
  });

  it('starts a new search from the first page', () => {
    fixture.componentInstance.currentPage = 2;
    fixture.componentInstance.searchTerm = 'bag';

    fixture.componentInstance.search();

    expect(productService.searchProducts).toHaveBeenCalledWith('bag', 0, 12);
  });

  it('loads the selected catalog page', () => {
    fixture.componentInstance.totalPages = 3;

    fixture.componentInstance.changePage(1);

    expect(productService.searchProducts).toHaveBeenCalledWith('', 1, 12);
  });
});