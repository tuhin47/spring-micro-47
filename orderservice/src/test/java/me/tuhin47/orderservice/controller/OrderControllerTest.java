package me.tuhin47.orderservice.controller;

import me.tuhin47.orderservice.dummy.TopOrderDtoDummy;
import me.tuhin47.config.redis.UserRedis;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.orderservice.payload.request.OrderRequest;
import me.tuhin47.orderservice.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
                                                .productId("product-1")
                                                .quantity(2)
                                                .totalAmount(50)
                                                .paymentMode(PaymentMode.CASH)
                                                .build();
        UserRedis userRedis = new UserRedis("user@example.com", "user-1", "User", "password", "local", Set.of("ROLE_USER"), null);
        when(orderService.createOrder(orderRequest, "user-1")).thenReturn("order-1");

        ResponseEntity<String> response = orderController.createOrder(orderRequest, userRedis);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("order-1", response.getBody());
        verify(orderService).createOrder(orderRequest, "user-1");
    }

}