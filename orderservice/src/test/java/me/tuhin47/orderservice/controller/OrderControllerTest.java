package me.tuhin47.orderservice.controller;

import me.tuhin47.orderservice.dummy.TopOrderDtoDummy;
import me.tuhin47.config.security.AuthenticatedUser;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.orderservice.payload.request.OrderLineRequest;
import me.tuhin47.orderservice.payload.request.OrderRequest;
import me.tuhin47.orderservice.payload.response.OrderResponseWithDetails;
import me.tuhin47.orderservice.payload.response.OrderSummaryResponse;
import me.tuhin47.orderservice.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import me.tuhin47.payload.response.TopOrderDto;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderController orderController;

    @Test
    public void getTop10OrderByDateRange_shouldReturnTop10Orders() {
        // Given
        Instant startDate = Instant.now();
        Instant endDate = startDate.plusSeconds(60);
        List<TopOrderDto> expectedTop10Orders = Arrays.asList(TopOrderDtoDummy.getFirstTopOrderDto(), TopOrderDtoDummy.getSecondTopOrderDto());
        when(orderService.getTop10OrderByDateRange(any(Instant.class), any(Instant.class))).thenReturn(expectedTop10Orders);

        // When
        ResponseEntity<List<TopOrderDto>> responseEntity = orderController.getTop10OrderByDateRange(startDate, endDate);

        // Then
        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals(expectedTop10Orders, responseEntity.getBody());
    }

    @Test
    public void createOrder_shouldPassAuthenticatedUserToService() {
        OrderRequest orderRequest = OrderRequest.builder()
                                                .items(List.of(OrderLineRequest.builder()
                                                                               .productId("product-1")
                                                                               .quantity(2)
                                                                               .build()))
                                                .paymentMode(PaymentMode.CASH)
                                                .build();
        AuthenticatedUser user = new AuthenticatedUser("user-1", "user@example.com", "User", Set.of("ROLE_USER"));
        when(orderService.createOrder(orderRequest, "user-1")).thenReturn("order-1");

        ResponseEntity<String> response = orderController.createOrder(orderRequest, user);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("order-1", response.getBody());
        verify(orderService).createOrder(orderRequest, "user-1");
    }

    @Test
    public void getMyOrders_shouldScopeTheRequestToAuthenticatedUser() {
        AuthenticatedUser user = new AuthenticatedUser("user-1", "user@example.com", "User", Set.of("ROLE_USER"));
        Page<OrderSummaryResponse> expected = new PageImpl<>(List.of());
        when(orderService.getMyOrders("user-1", 0, 10)).thenReturn(expected);

        ResponseEntity<Page<OrderSummaryResponse>> response = orderController.getMyOrders(user, 0, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(orderService).getMyOrders("user-1", 0, 10);
    }

    @Test
    public void getOrderDetails_shouldPassAuthenticatedUserForOwnershipCheck() {
        AuthenticatedUser user = new AuthenticatedUser("user-1", "user@example.com", "User", Set.of("ROLE_USER"));
        OrderResponseWithDetails expected = new OrderResponseWithDetails("order-1", 1, Instant.now(), "CREATED",
            25, null, null, List.of());
        when(orderService.getOrderDetails("order-1", "user-1")).thenReturn(expected);

        ResponseEntity<OrderResponseWithDetails> response = orderController.getOrderDetails("order-1", user);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(orderService).getOrderDetails("order-1", "user-1");
    }

}