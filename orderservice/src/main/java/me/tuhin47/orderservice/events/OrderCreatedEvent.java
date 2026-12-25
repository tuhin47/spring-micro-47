package me.tuhin47.orderservice.events;

import lombok.Data;

import java.time.Instant;

@Data
public class OrderCreatedEvent {

    private String orderId;
    private String productId;
    private String userId;
//    private String addressId;
    private long quantity;
    private double amount;
    private Instant orderDate;
    private String orderStatus;
}
