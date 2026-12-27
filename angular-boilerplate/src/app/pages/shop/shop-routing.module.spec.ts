import { productRoutes } from '../product/product-routing.module';
import { shopRoutes } from './shop-routing.module';

describe('Storefront route access', () => {
  it('allows customer-role users to access catalog and detail routes', () => {
    expect(shopRoutes.length).toBe(6);
    shopRoutes.forEach(route => {
      expect(route.data?.['roles']).toEqual(['ROLE_USER']);
    });
  });

  it('keeps the existing product administration route restricted to administrators', () => {
    expect(productRoutes[0].data?.['roles']).toEqual(['ROLE_ADMIN']);
  });
});