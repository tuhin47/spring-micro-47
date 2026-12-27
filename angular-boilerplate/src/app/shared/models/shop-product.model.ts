export interface ProductSummary {
  productId: string;
  productName: string;
  price: number;
  quantity: number;
}

export interface ProductDetails {
  id: string;
  productName: string;
  price: number;
  discount: number;
  quantity: number;
  productType: string;
}

export interface ProductPage<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}