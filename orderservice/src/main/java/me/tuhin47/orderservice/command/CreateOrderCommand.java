package me.tuhin47.orderservice.command;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;



@Data
@Builder
public class CreateOrderCommand {

    private String orderId;
    private String productId;
    private String userId;
//    private String addressId;
    private long quantity;
    private double amount;
    private Instant orderDate;
    private String orderStatus;
}
