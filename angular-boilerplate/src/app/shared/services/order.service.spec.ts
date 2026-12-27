import { of } from 'rxjs';
import { CreateOrderRequest } from '@models/order.model';
import { ApiService } from '@services/api.service';
import { OrderApiService } from './order.service';

describe('OrderApiService', () => {
  let apiService: jasmine.SpyObj<ApiService>;
  let service: OrderApiService;

  beforeEach(() => {
    apiService = jasmine.createSpyObj<ApiService>('ApiService', ['postText', 'get']);
    apiService.postText.and.returnValue(of('order-1'));
    apiService.get.and.returnValue(of({}));
    service = new OrderApiService(apiService);
  });

  it('submits the cart to the order endpoint using a text response for the order ID', () => {
    const request: CreateOrderRequest = {
      items: [{ productId: 'p-1', quantity: 2 }],
      paymentMode: 'DEBIT_CARD'
    };

    service.createOrder(request);

    expect(apiService.postText).toHaveBeenCalledWith('order', request);
  });

  it('loads the current customer order page', () => {
    service.getMyOrders(2, 5);

    expect(apiService.get).toHaveBeenCalledWith('order/my?page=2&size=5');
  });
});