package me.tuhin47.orderservice.command;

import lombok.Builder;
import lombok.Data;
import me.tuhin47.core.enums.PaymentMode;
import me.tuhin47.orderservice.events.OrderLineData;

import java.time.Instant;
import java.util.List;



@Data
@Builder
public class CreateOrderCommand {

    private String orderId;
    private String productId;
    private String userId;
//    private String addressId;
    private long quantity;
    private double amount;
    private List<OrderLineData> items;
    private PaymentMode paymentMode;
    private Instant orderDate;
    private String orderStatus;
}
