import { ProductDetails } from '@models/shop-product.model';
import { CartService } from './cart.service';

describe('CartService', () => {
  let service: CartService;

  const product: ProductDetails = {
    id: 'p-1',
    productName: 'Canvas bag',
    price: 24,
    discount: 0,
    quantity: 2,
    productType: 'ACCESSORY'
  };

  beforeEach(() => {
    service = new CartService();
  });

  it('adds products, adjusts quantities, and calculates the estimated subtotal', () => {
    expect(service.addProduct(product)).toBeTrue();
    expect(service.addProduct(product)).toBeTrue();
    expect(service.itemCount).toBe(2);
    expect(service.subtotal).toBe(48);

    expect(service.setQuantity('p-1', 1)).toBeTrue();
    expect(service.subtotal).toBe(24);
  });

  it('rejects quantities above known stock and supports removing cart lines', () => {
    service.addProduct(product);

    expect(service.setQuantity('p-1', 3)).toBeFalse();
    service.removeProduct('p-1');

    expect(service.items.length).toBe(0);
    expect(service.subtotal).toBe(0);
  });
});