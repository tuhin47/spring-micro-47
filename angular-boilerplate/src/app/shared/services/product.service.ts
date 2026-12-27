import { Injectable } from '@angular/core';
import { ApiService } from '@services/api.service';
import { Observable } from 'rxjs';
import { SearchOperationEnum } from '@enums/search-operation.enum';
import { ProductDetails, ProductPage, ProductSummary } from '@models/shop-product.model';

@Injectable({
  providedIn: 'root'
})
export class ProductService {

  constructor(private apiService: ApiService) {
  }

  getExcelData(): Observable<any> {
    return this.apiService.postExport('product/excel?all=true');
  }

  getAllData(param: any[]): Observable<any> {
    return this.apiService.post('product/all', param);
  }

  searchProducts(searchTerm: string, page = 0, size = 12): Observable<ProductPage<ProductSummary>> {
    const value = searchTerm.trim();
    const criteria = value ? [{
      key: 'productName',
      operation: SearchOperationEnum.MATCH,
      value,
      groupId: 'shop-search'
    }] : [];

    return this.apiService.post(`product/all?page=${page}&size=${size}&sort=productName,asc`, criteria);
  }

  getProductById(productId: string): Observable<ProductDetails> {
    return this.apiService.get(`product/${encodeURIComponent(productId)}`);
  }
}
