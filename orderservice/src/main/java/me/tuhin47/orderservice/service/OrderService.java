package me.tuhin47.orderservice.service;

import me.tuhin47.orderservice.payload.request.OrderRequest;
import me.tuhin47.orderservice.payload.response.OrderResponseWithDetails;
import me.tuhin47.orderservice.payload.response.OrderSummaryResponse;
import me.tuhin47.payload.response.TopOrderDto;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

public interface OrderService {

    OrderResponseWithDetails getOrderDetails(String orderId, String userId);

    Page<OrderSummaryResponse> getMyOrders(String userId, int page, int size);

    String createOrder(OrderRequest orderRequest, String userId);

    List<TopOrderDto> getTop10OrderByDateRange(Instant orderDateStart, Instant orderDateEnd);
}
