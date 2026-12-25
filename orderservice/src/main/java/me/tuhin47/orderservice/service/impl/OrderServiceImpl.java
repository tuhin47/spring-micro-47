package me.tuhin47.orderservice.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.tuhin47.client.PaymentService;
import me.tuhin47.client.ProductService;
import me.tuhin47.client.UserService;
import me.tuhin47.config.exception.common.OrderServiceExceptions;
import me.tuhin47.config.utils.ComputableFutureRequestHandler;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.orderservice.command.CreateOrderCommand;
import me.tuhin47.orderservice.events.OrderCreatedEvent;
import me.tuhin47.orderservice.model.Order;
import me.tuhin47.orderservice.payload.mapper.OrderMapper;
import me.tuhin47.orderservice.payload.request.OrderRequest;
import me.tuhin47.orderservice.payload.response.OrderResponseWithDetails;
import me.tuhin47.orderservice.repository.OrderRepository;
import me.tuhin47.orderservice.service.OrderService;
import me.tuhin47.payload.response.*;
import me.tuhin47.saga.events.OrderCancelledEvent;
import me.tuhin47.saga.events.OrderCompletedEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final PaymentService paymentService;
    private final UserService userService;
    private final ObjectProvider<ComputableFutureRequestHandler> computableFutureRequestHandlerProvider;
    private final CommandGateway commandGateway;


    @Override
    public OrderResponseWithDetails getOrderDetails(String orderId) {

        Order order = orderRepository.findById(orderId)
                                     .orElseThrow(() -> OrderServiceExceptions.ORDER_NOT_FOUND.apply(orderId));
        ComputableFutureRequestHandler computableFutureRequestHandler = computableFutureRequestHandlerProvider.getObject();
        computableFutureRequestHandler.addResponse(() -> productService.getProductById(order.getProductId()));
        computableFutureRequestHandler.addResponse(() -> paymentService.getPaymentDetailsByOrderId(order.getId()));
        List<BaseResponse> responseList = computableFutureRequestHandler.getResponseList(false);

        ProductResponse productResponse = null;
        PaymentResponse paymentResponse = null;
        for (BaseResponse response : responseList) {
            switch (response) {
                case ProductResponse res -> productResponse = res;
                case PaymentResponse res -> paymentResponse = res;
                case null, default -> {
                }
            }
        }
        return orderMapper.toDtoWithDetails(order, productResponse, paymentResponse);

    }

    @Override
    public String createOrder(OrderRequest orderRequest, String userId) {
        String orderId = UUID.randomUUID().toString();
        CreateOrderCommand createOrderCommand = CreateOrderCommand.builder()
                                                                  .orderId(orderId)
                                                                  .productId(orderRequest.getProductId())
                                                                  .userId(userId)
                                                                  .quantity(orderRequest.getQuantity())
                                                                  .amount(orderRequest.getTotalAmount())
                                                                  .orderDate(Instant.now())
                                                                  .orderStatus("CREATED")
                                                                  .build();

        log.info("Sending order creation command: {}", createOrderCommand);
        commandGateway.sendAndWait(createOrderCommand);
        return orderId;
    }

    @Override
    public List<TopOrderDto> getTop10OrderByDateRange(Instant orderDateStart, Instant orderDateEnd) {
        List<TopOrderDto> approved = orderRepository.getTopOrderByDateRange(orderDateStart, orderDateEnd, "APPROVED", PageRequest.of(0, 10))
                                                    .getContent();

        String[] ids = approved.stream().map(TopOrderDto::getBuyerId).toList().toArray(new String[0]);

        if (ids.length <= 0) {
            return approved;
        }

        Map<String, UserResponse> collect = Objects.requireNonNull(userService.getAllUsers(ids)
                                                                              .getBody())
                                                   .stream()
                                                   .collect(Collectors.toMap(UserResponse::getId, Function.identity()));
        approved.forEach(
            topOrderDto -> {
                UserResponse userResponse = collect.get(topOrderDto.getBuyerId());
                topOrderDto.setUserResponse(userResponse);
            }
        );

        return approved;
    }


    @EventHandler
    public void on(OrderCreatedEvent event) {
        log.info("OrderServiceImpl | placeOrder | Creating Order with Status CREATED");
        Order order = Order.builder()
                           .id(event.getOrderId())
                           .amount(event.getAmount())
                           .orderStatus(event.getOrderStatus())
                           .productId(event.getProductId())
                           .orderDate(event.getOrderDate())
                           .quantity(event.getQuantity())
                           .build();
        orderRepository.save(order);
    }

    @EventHandler
    public void on(OrderCompletedEvent event) {
        updateOrderStatus(event, event.getOrderId(), event.getOrderStatus());
    }

    @EventHandler
    public void on(OrderCancelledEvent event) {
        updateOrderStatus(event, event.getOrderId(), event.getOrderStatus());
    }

    private void updateOrderStatus(Object event, String id, String status) {
        log.info("on() called with: event = [{}]", event);
        // TODO
    }
}
