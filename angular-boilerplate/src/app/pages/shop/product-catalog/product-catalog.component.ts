import { Component, OnInit } from '@angular/core';
import { ProductSummary } from '@models/shop-product.model';
import { ProductService } from '@services/product.service';

@Component({
  selector: 'app-product-catalog',
  templateUrl: './product-catalog.component.html'
})
export class ProductCatalogComponent implements OnInit {
  products: ProductSummary[] = [];
  searchTerm = '';
  currentPage = 0;
  pageSize = 12;
  totalPages = 0;
  loading = false;
  errorMessage = '';

  constructor(private productService: ProductService) {
  }

  ngOnInit(): void {
    this.loadProducts();
  }

  search(): void {
    this.currentPage = 0;
    this.loadProducts();
  }

  clearSearch(): void {
    this.searchTerm = '';
    this.search();
  }

  changePage(page: number): void {
    if (page < 0 || page >= this.totalPages || page === this.currentPage) {
      return;
    }
    this.currentPage = page;
    this.loadProducts();
  }

  private loadProducts(): void {
    this.loading = true;
    this.errorMessage = '';
    this.productService.searchProducts(this.searchTerm, this.currentPage, this.pageSize).subscribe({
      next: response => {
        this.products = response.content;
        this.totalPages = response.totalPages;
        this.loading = false;
      },
      error: () => {
        this.products = [];
        this.totalPages = 0;
        this.errorMessage = 'Could not load products. Please try again.';
        this.loading = false;
      }
    });
  }
}