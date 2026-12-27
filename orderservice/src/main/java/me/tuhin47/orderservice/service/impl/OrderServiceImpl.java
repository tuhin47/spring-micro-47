package me.tuhin47.orderservice.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.tuhin47.client.PaymentService;
import me.tuhin47.client.ProductService;
import me.tuhin47.client.UserService;
import me.tuhin47.config.exception.common.OrderServiceExceptions;
import me.tuhin47.config.exception.common.ProductServiceExceptions;
import me.tuhin47.config.utils.ComputableFutureRequestHandler;
import me.tuhin47.orderservice.command.CreateOrderCommand;
import me.tuhin47.orderservice.events.OrderCreatedEvent;
import me.tuhin47.orderservice.events.OrderLineData;
import me.tuhin47.orderservice.model.Order;
import me.tuhin47.orderservice.model.OrderLine;
import me.tuhin47.orderservice.payload.mapper.OrderMapper;
import me.tuhin47.orderservice.payload.request.OrderLineRequest;
import me.tuhin47.orderservice.payload.request.OrderRequest;
import me.tuhin47.orderservice.payload.response.OrderLineResponse;
import me.tuhin47.orderservice.payload.response.OrderResponseWithDetails;
import me.tuhin47.orderservice.payload.response.OrderSummaryResponse;
import me.tuhin47.orderservice.repository.OrderRepository;
import me.tuhin47.orderservice.service.OrderService;
import me.tuhin47.payload.response.*;
import me.tuhin47.saga.events.OrderCancelledEvent;
import me.tuhin47.saga.events.OrderCompletedEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
    public OrderResponseWithDetails getOrderDetails(String orderId, String userId) {

        Order order = orderRepository.findById(orderId)
                                     .orElseThrow(() -> OrderServiceExceptions.ORDER_NOT_FOUND.apply(orderId));
        String ownerId = order.getUserId() == null ? order.getCreatedBy() : order.getUserId();
        if (userId == null || userId.isBlank() || !Objects.equals(userId, ownerId)) {
            throw OrderServiceExceptions.ORDER_NOT_FOUND.apply(orderId);
        }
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
        List<OrderLineResponse> items = order.getItems().stream()
            .map(item -> new OrderLineResponse(item.getProductId(), item.getProductName(), item.getQuantity(),
                item.getUnitPrice(), item.getUnitPrice() * item.getQuantity()))
            .toList();
        if (items.isEmpty() && order.getProductId() != null) {
            double unitPrice = order.getQuantity() > 0 ? order.getAmount() / order.getQuantity() : order.getAmount();
            String productName = productResponse == null ? null : productResponse.getProductName();
            items = List.of(new OrderLineResponse(order.getProductId(), productName, order.getQuantity(), unitPrice, order.getAmount()));
        }
        return orderMapper.toDtoWithDetails(order, productResponse, paymentResponse, items);

    }

    @Override
    public Page<OrderSummaryResponse> getMyOrders(String userId, int page, int size) {
        if (userId == null || userId.isBlank() || page < 0 || size < 1 || size > 100) {
            throw OrderServiceExceptions.INVALID_ORDER_PAGE.get();
        }
        return orderRepository.findOwnedByUserId(userId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderDate")))
                              .map(order -> new OrderSummaryResponse(order.getId(), order.getOrderDate(), order.getOrderStatus(),
                                  order.getAmount(), order.getQuantity(), order.getPaymentMode()));
    }

    @Override
    public String createOrder(OrderRequest orderRequest, String userId) {
        List<OrderLineData> items = validateAndPriceOrder(orderRequest);
        BigDecimal total = items.stream()
                                .map(item -> BigDecimal.valueOf(item.getUnitPrice()).multiply(BigDecimal.valueOf(item.getQuantity())))
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
        double amount = total.doubleValue();
        if (!Double.isFinite(amount)) {
            throw OrderServiceExceptions.INVALID_PRODUCT_PRICE.get();
        }
        long quantity = 0;
        try {
            for (OrderLineData item : items) {
                quantity = Math.addExact(quantity, item.getQuantity());
            }
        } catch (ArithmeticException exception) {
            throw OrderServiceExceptions.INVALID_ORDER_LINE.get();
        }

        String orderId = UUID.randomUUID().toString();
        CreateOrderCommand createOrderCommand = CreateOrderCommand.builder()
                                                                  .orderId(orderId)
                                                                  .productId(items.getFirst().getProductId())
                                                                  .userId(userId)
                                                                  .quantity(quantity)
                                                                  .amount(amount)
                                                                  .items(items)
                                                                  .paymentMode(orderRequest.getPaymentMode())
                                                                  .orderDate(Instant.now())
                                                                  .orderStatus("CREATED")
                                                                  .build();

        log.info("Sending order creation command: {}", createOrderCommand);
        commandGateway.sendAndWait(createOrderCommand);
        return orderId;
    }

    private List<OrderLineData> validateAndPriceOrder(OrderRequest orderRequest) {
        if (orderRequest == null || orderRequest.getItems() == null || orderRequest.getItems().isEmpty()
            || orderRequest.getPaymentMode() == null) {
            throw OrderServiceExceptions.INVALID_ORDER.get();
        }

        Map<String, Long> requestedQuantities = new LinkedHashMap<>();
        for (OrderLineRequest item : orderRequest.getItems()) {
            if (item == null || item.getProductId() == null || item.getProductId().isBlank() || item.getQuantity() <= 0) {
                throw OrderServiceExceptions.INVALID_ORDER_LINE.get();
            }
            try {
                requestedQuantities.merge(item.getProductId(), item.getQuantity(), Math::addExact);
            } catch (ArithmeticException exception) {
                throw OrderServiceExceptions.INVALID_ORDER_LINE.get();
            }
        }

        List<OrderLineData> items = new ArrayList<>();
        requestedQuantities.forEach((productId, quantity) -> {
            ProductResponse product = productService.getProductById(productId).getBody();
            if (product == null || !Objects.equals(productId, product.getId())) {
                throw ProductServiceExceptions.PRODUCT_NOT_FOUND.apply(productId);
            }
            if (product.getQuantity() < quantity) {
                throw ProductServiceExceptions.INSUFFICIENT_QUANTITY.get();
            }
            if (!Double.isFinite(product.getPrice()) || product.getPrice() < 0) {
                throw OrderServiceExceptions.INVALID_PRODUCT_PRICE.get();
            }
            items.add(OrderLineData.builder()
                                  .productId(productId)
                                  .productName(product.getProductName())
                                  .quantity(quantity)
                                  .unitPrice(product.getPrice())
                                  .build());
        });
        return items;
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
        List<OrderLineData> eventItems = event.getItems();
        if (eventItems == null || eventItems.isEmpty()) {
            if (event.getProductId() == null) {
                eventItems = List.of();
            } else {
                double unitPrice = event.getQuantity() > 0 ? event.getAmount() / event.getQuantity() : 0;
                eventItems = List.of(OrderLineData.builder()
                                                   .productId(event.getProductId())
                                                   .quantity(event.getQuantity())
                                                   .unitPrice(unitPrice)
                                                   .build());
            }
        }
        Order order = Order.builder()
                           .id(event.getOrderId())
                           .amount(event.getAmount())
                           .orderStatus(event.getOrderStatus())
                           .userId(event.getUserId())
                           .paymentMode(event.getPaymentMode())
                           .productId(event.getProductId() == null && !eventItems.isEmpty()
                               ? eventItems.getFirst().getProductId() : event.getProductId())
                           .orderDate(event.getOrderDate())
                           .quantity(event.getQuantity() > 0 ? event.getQuantity()
                               : eventItems.stream().mapToLong(OrderLineData::getQuantity).sum())
                           .items(new ArrayList<>())
                           .build();
        for (OrderLineData item : eventItems) {
            order.getItems().add(OrderLine.builder()
                                          .id(UUID.randomUUID().toString())
                                          .order(order)
                                          .productId(item.getProductId())
                                          .productName(item.getProductName())
                                          .quantity(item.getQuantity())
                                          .unitPrice(item.getUnitPrice())
                                          .build());
        }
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
        Order order = orderRepository.findById(id)
                                     .orElseThrow(() -> OrderServiceExceptions.ORDER_NOT_FOUND.apply(id));
        order.setOrderStatus(status);
        orderRepository.save(order);
    }
}
