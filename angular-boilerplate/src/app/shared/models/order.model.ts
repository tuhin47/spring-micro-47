export type PaymentMode = 'CASH' | 'PAYPAL' | 'DEBIT_CARD' | 'CREDIT_CARD' | 'APPLE_PAY';

export interface OrderLineRequest {
  productId: string;
  quantity: number;
}

export interface CreateOrderRequest {
  items: OrderLineRequest[];
  paymentMode: PaymentMode;
}

export interface PaymentResult {
  paymentStatus: string;
  paymentMode: PaymentMode | null;
  amount: number;
}

export interface OrderLineDetails {
  productId: string;
  productName: string | null;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface OrderDetails {
  id: string;
  quantity: number;
  orderDate: string;
  orderStatus: string;
  amount: number;
  paymentResponse?: PaymentResult | null;
  items: OrderLineDetails[];
}

export interface OrderSummary {
  id: string;
  orderDate: string;
  orderStatus: string;
  amount: number;
  quantity: number;
  paymentMode: PaymentMode | null;
}

export interface PageResponse<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}