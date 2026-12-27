import { of } from 'rxjs';
import { ApiService } from '@services/api.service';
import { ProductService } from './product.service';

describe('ProductService', () => {
  let apiService: jasmine.SpyObj<ApiService>;
  let service: ProductService;

  beforeEach(() => {
    apiService = jasmine.createSpyObj<ApiService>('ApiService', ['post', 'get']);
    apiService.post.and.returnValue(of({}));
    apiService.get.and.returnValue(of({}));
    service = new ProductService(apiService);
  });

  it('searches the paginated catalog with the requested product name', () => {
    service.searchProducts('  jacket  ', 2, 8);

    expect(apiService.post).toHaveBeenCalledWith(
      'product/all?page=2&size=8&sort=productName,asc',
      [{ key: 'productName', operation: 'MATCH', value: 'jacket', groupId: 'shop-search' }]
    );
  });

  it('loads product details by ID', () => {
    service.getProductById('item/123');

    expect(apiService.get).toHaveBeenCalledWith('product/item%2F123');
  });
});