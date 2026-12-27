package me.tuhin47.orderservice.service;

import me.tuhin47.client.PaymentService;
import me.tuhin47.client.ProductService;
import me.tuhin47.client.UserService;
import me.tuhin47.config.exception.apierror.CustomException;
import me.tuhin47.config.exception.apierror.EntityNotFoundException;
import me.tuhin47.config.utils.ComputableFutureRequestHandler;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.orderservice.command.CreateOrderCommand;
import me.tuhin47.orderservice.dummy.TopOrderDtoDummy;
import me.tuhin47.orderservice.events.OrderCreatedEvent;
import me.tuhin47.orderservice.events.OrderLineData;
import me.tuhin47.orderservice.model.Order;
import me.tuhin47.orderservice.model.OrderLine;
import me.tuhin47.orderservice.payload.mapper.OrderMapper;
import me.tuhin47.orderservice.payload.request.OrderLineRequest;
import me.tuhin47.orderservice.payload.request.OrderRequest;
import me.tuhin47.orderservice.payload.response.OrderResponseWithDetails;
import me.tuhin47.orderservice.payload.response.OrderSummaryResponse;
import me.tuhin47.orderservice.repository.OrderRepository;
import me.tuhin47.orderservice.service.impl.OrderServiceImpl;
import me.tuhin47.payload.response.BaseResponse;
import me.tuhin47.payload.response.PaymentResponse;
import me.tuhin47.payload.response.ProductResponse;
import me.tuhin47.payload.response.TopOrderDto;
import me.tuhin47.saga.events.OrderCancelledEvent;
import me.tuhin47.saga.events.OrderCompletedEvent;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class OrderServiceImplTest {

    private OrderServiceImpl orderService;
    private OrderRepository orderRepository;
    private ProductService productService;
    private PaymentService paymentService;
    private UserService userService;
    private ObjectProvider<ComputableFutureRequestHandler> computableFutureRequestHandlerProvider;
    private ComputableFutureRequestHandler computableFutureRequestHandler;
    private CommandGateway commandGateway;
    private List<BaseResponse> responses;

    @BeforeEach
    void setup() {
        orderRepository = mock(OrderRepository.class);
        productService = mock(ProductService.class);
        paymentService = mock(PaymentService.class);
        userService = mock(UserService.class);
        computableFutureRequestHandlerProvider = mock(ObjectProvider.class);
        computableFutureRequestHandler = mock(ComputableFutureRequestHandler.class);
        commandGateway = mock(CommandGateway.class);
        when(computableFutureRequestHandlerProvider.getObject()).thenReturn(computableFutureRequestHandler);
        responses = new ArrayList<>();
        when(computableFutureRequestHandler.addResponse(any())).thenAnswer(invocation -> {
            Supplier<ResponseEntity<?>> responseSupplier = invocation.getArgument(0);
            try {
                ResponseEntity<?> response = responseSupplier.get();
                responses.add((BaseResponse) response.getBody());
                return CompletableFuture.completedFuture(response);
            } catch (RuntimeException exception) {
                return CompletableFuture.failedFuture(exception);
            }
        });
        when(computableFutureRequestHandler.getResponseList(false)).thenAnswer(invocation -> responses);
        var orderMapper = Mappers.getMapper(OrderMapper.class);
        orderService = new OrderServiceImpl(orderMapper, orderRepository, productService, paymentService, userService,
            computableFutureRequestHandlerProvider, commandGateway);
    }

    @DisplayName("Get Order - Success Scenario")
    @Test
    void test_When_Order_Success() {
        //Mocking
        Order order = getMockOrder();
        order.setAmount(40);
        order.setQuantity(2);
        order.setItems(List.of(OrderLine.builder()
                                        .id("line-1")
                                        .order(order)
                                        .productId("1")
                                        .productName("Snapshot product")
                                        .quantity(2)
                                        .unitPrice(20)
                                        .build()));
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        when(productService.getProductById(order.getProductId())).thenReturn(getMockProductResponse());

        when(paymentService.getPaymentDetailsByOrderId(order.getId())).thenReturn(getMockPaymentResponse());

        //Actual
        OrderResponseWithDetails orderResponse = orderService.getOrderDetails("1", "user-123");

        //Verification
        verify(orderRepository, times(1)).findById(anyString());
        verify(computableFutureRequestHandlerProvider).getObject();
        //Assert
        assertNotNull(orderResponse);
        assertEquals(order.getId(), orderResponse.id());
        assertEquals(1, orderResponse.items().size());
        assertEquals("Snapshot product", orderResponse.items().getFirst().productName());
        assertEquals(40, orderResponse.items().getFirst().lineTotal());
    }

    @Test
    void getOrderDetails_whenPaymentIsNotFound_returnsOrderWithoutPaymentDetails() {
        Order order = getMockOrder();
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(productService.getProductById(order.getProductId())).thenReturn(getMockProductResponse());
        when(paymentService.getPaymentDetailsByOrderId(order.getId()))
            .thenThrow(new CustomException("Payment not found", "PAYMENT_NOT_FOUND", HttpStatus.NOT_FOUND.value()));

        OrderResponseWithDetails response = orderService.getOrderDetails(order.getId(), "user-123");

        assertEquals(order.getId(), response.id());
        assertNotNull(response.productResponse());
        assertNull(response.paymentResponse());
    }

    @DisplayName("Get Orders - Failure Scenario")
    @Test
    void test_When_Get_Order_NOT_FOUND_then_Not_Found() {

        when(orderRepository.findById(anyString())).thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class,
            () -> orderService.getOrderDetails("1", "user-123"));
        assertEquals("Order was not found for parameters {id=1}", exception.getMessage());

        verify(orderRepository, times(1)).findById(anyString());
    }

    @Test
    void getOrderDetails_rejectsAnotherCustomersOrder() {
        Order order = getMockOrder();
        order.setUserId("owner-1");
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThrows(EntityNotFoundException.class, () -> orderService.getOrderDetails(order.getId(), "user-123"));
        verify(computableFutureRequestHandlerProvider, never()).getObject();
    }

    @Test
    void getOrderDetails_allowsLegacyOrdersOwnedByAuditUser() {
        Order order = getMockOrder();
        order.setUserId(null);
        order.setCreatedBy("user-123");
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(productService.getProductById(order.getProductId())).thenReturn(getMockProductResponse());
        when(paymentService.getPaymentDetailsByOrderId(order.getId())).thenReturn(getMockPaymentResponse());

        OrderResponseWithDetails response = orderService.getOrderDetails(order.getId(), "user-123");

        assertEquals(order.getId(), response.id());
    }

    @Test
    void getMyOrders_returnsOnlyTheAuthenticatedCustomersPage() {
        Order order = getMockOrder();
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "orderDate"));
        when(orderRepository.findOwnedByUserId("user-123", pageable))
            .thenReturn(new PageImpl<>(List.of(order), pageable, 1));

        Page<OrderSummaryResponse> result = orderService.getMyOrders("user-123", 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("1", result.getContent().getFirst().id());
        assertEquals("user-123", order.getUserId());
        verify(orderRepository).findOwnedByUserId("user-123", pageable);
    }

    @DisplayName("Create Order - Dispatches Command Without Saving Projection")
    @Test
    void createOrder_dispatchesCommand_withoutSavingProjection() {
        OrderRequest orderRequest = OrderRequest.builder()
                                                .items(List.of(
                                                    OrderLineRequest.builder().productId("1").quantity(2).build(),
                                                    OrderLineRequest.builder().productId("2").quantity(3).build()
                                                ))
                                                .paymentMode(PaymentMode.CASH)
                                                .build();
        when(productService.getProductById("1")).thenReturn(ResponseEntity.ok(ProductResponse.builder()
                                                                                              .id("1")
                                                                                              .price(100)
                                                                                              .quantity(100)
                                                                                              .build()));
        when(productService.getProductById("2")).thenReturn(ResponseEntity.ok(ProductResponse.builder()
                                                                                              .id("2")
                                                                                              .price(50)
                                                                                              .quantity(100)
                                                                                              .build()));

        String orderId = orderService.createOrder(orderRequest, "user-123");

        var commandCaptor = org.mockito.ArgumentCaptor.forClass(CreateOrderCommand.class);
        verify(commandGateway).sendAndWait(commandCaptor.capture());
        verify(orderRepository, never()).save(any(Order.class));

        CreateOrderCommand command = commandCaptor.getValue();
        assertEquals(orderId, command.getOrderId());
        assertDoesNotThrow(() -> UUID.fromString(orderId));
        assertEquals("user-123", command.getUserId());
        assertEquals("1", command.getProductId());
        assertEquals(5, command.getQuantity());
        assertEquals(350, command.getAmount());
        assertEquals(PaymentMode.CASH, command.getPaymentMode());
        assertEquals(List.of(
            OrderLineData.builder().productId("1").quantity(2).unitPrice(100).build(),
            OrderLineData.builder().productId("2").quantity(3).unitPrice(50).build()
        ), command.getItems());
        assertEquals("CREATED", command.getOrderStatus());
        assertNotNull(command.getOrderDate());
    }

    @Test
    void createOrder_rejectsInsufficientProductQuantity() {
        when(productService.getProductById("1")).thenReturn(ResponseEntity.ok(ProductResponse.builder()
                                                                                              .id("1")
                                                                                              .price(100)
                                                                                              .quantity(9)
                                                                                              .build()));

        CustomException exception = assertThrows(CustomException.class,
            () -> orderService.createOrder(getMockOrderRequest(), "user-123"));

        assertEquals("INSUFFICIENT_QUANTITY", exception.getErrorCode());
        verify(commandGateway, never()).sendAndWait(any(CreateOrderCommand.class));
    }

    @Test
    void createOrder_rejectsMissingProduct() {
        when(productService.getProductById("1")).thenReturn(ResponseEntity.ok(null));

        assertThrows(EntityNotFoundException.class, () -> orderService.createOrder(getMockOrderRequest(), "user-123"));
        verify(commandGateway, never()).sendAndWait(any(CreateOrderCommand.class));
    }

    @Test
    void createOrder_rejectsEmptyCart() {
        OrderRequest request = OrderRequest.builder().items(List.of()).paymentMode(PaymentMode.CASH).build();

        CustomException exception = assertThrows(CustomException.class, () -> orderService.createOrder(request, "user-123"));

        assertEquals("INVALID_ORDER", exception.getErrorCode());
        verify(commandGateway, never()).sendAndWait(any(CreateOrderCommand.class));
    }

    @Test
    void onOrderCreated_persistsOwnerAndAllOrderLines() {
        OrderCreatedEvent event = new OrderCreatedEvent();
        event.setOrderId("order-123");
        event.setUserId("user-123");
        event.setOrderStatus("CREATED");
        event.setOrderDate(Instant.now());
        event.setAmount(52.5);
        event.setPaymentMode(PaymentMode.CASH);
        event.setItems(List.of(
            OrderLineData.builder().productId("product-1").productName("Canvas bag").quantity(2).unitPrice(10).build(),
            OrderLineData.builder().productId("product-2").productName("Travel mug").quantity(1).unitPrice(32.5).build()
        ));

        orderService.on(event);

        var orderCaptor = org.mockito.ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        Order order = orderCaptor.getValue();
        assertEquals("user-123", order.getUserId());
        assertEquals(PaymentMode.CASH, order.getPaymentMode());
        assertEquals(2, order.getItems().size());
        assertEquals("product-2", order.getItems().get(1).getProductId());
        assertEquals("Travel mug", order.getItems().get(1).getProductName());
        assertEquals(32.5, order.getItems().get(1).getUnitPrice());
        assertEquals(order, order.getItems().get(0).getOrder());
    }

    @Test
    void orderStatusEventsUpdateThePersistedOrder() {
        Order order = getMockOrder();
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        OrderCompletedEvent completedEvent = OrderCompletedEvent.builder()
                                                                 .orderId(order.getId())
                                                                 .orderStatus("APPROVED")
                                                                 .build();

        orderService.on(completedEvent);

        assertEquals("APPROVED", order.getOrderStatus());
        verify(orderRepository).save(order);

        OrderCancelledEvent cancelledEvent = new OrderCancelledEvent();
        cancelledEvent.setOrderId(order.getId());
        cancelledEvent.setOrderStatus("CANCELLED");
        orderService.on(cancelledEvent);

        assertEquals("CANCELLED", order.getOrderStatus());
        verify(orderRepository, times(2)).save(order);
    }

    @DisplayName("Place Order - Payment Failed Scenario")
    @Test
    void test_when_Place_Order_Payment_Fails_then_Order_Placed() {
        //       TODO
    }

    private OrderRequest getMockOrderRequest() {
        return OrderRequest.builder()
                           .items(List.of(OrderLineRequest.builder().productId("1").quantity(10).build()))
                           .paymentMode(PaymentMode.CASH)
                           .build();
    }

    private ResponseEntity<PaymentResponse> getMockPaymentResponse() {
        return ResponseEntity.status(HttpStatus.OK).body(PaymentResponse.builder()
                                                                        .paymentDate(Instant.now())
                                                                        .paymentMode(PaymentMode.CASH)
                                                                        .amount(200)
                                                                        .orderId("1")
                                                                        .paymentStatus("ACCEPTED")
                                                                        .build());
    }

    private ResponseEntity<ProductResponse> getMockProductResponse() {
        ProductResponse iPhone = ProductResponse.builder()
                                                .id("2")
                                                .productName("iPhone")
                                                .price(100)
                                                .quantity(200)
                                                .build();
        return ResponseEntity.status(HttpStatus.OK).body(iPhone);
    }

    public static Order getMockOrder() {
        return Order.builder()
                    .orderStatus("PLACED")
                    .orderDate(Instant.now())
                    .id("1")
                    .amount(100)
                    .quantity(200)
                    .productId("1")
                    .userId("user-123")
                    .build();
    }

    @Test
    void getOrderDetails() {
        // TODO :
    }


    @Test
    void getTop10OrderByDateRange() {

        var topOrderDtos = Arrays.asList(
            TopOrderDtoDummy.getFirstTopOrderDto(),
            TopOrderDtoDummy.getSecondTopOrderDto()
        );
        // Given
        when(orderRepository.getTopOrderByDateRange(any(Instant.class), any(Instant.class), eq("APPROVED"), any(PageRequest.class)))
            .thenReturn(new PageImpl<>(topOrderDtos));
        when(userService.getAllUsers(any(String[].class)))
            .thenReturn(new ResponseEntity<>(Collections.emptyList(), HttpStatus.OK));


        // When
        List<TopOrderDto> result = orderService.getTop10OrderByDateRange(Instant.now(), Instant.now().plusSeconds(60));

        // Then
        assertEquals(2, result.size());
        assertEquals("buyer1", result.get(0).getBuyerId());
        assertEquals("buyer2", result.get(1).getBuyerId());
    }
}
