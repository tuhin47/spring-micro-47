package me.tuhin47.orderservice.payload.response;

import me.tuhin47.core.enums.PaymentMode;

import java.time.Instant;

public record OrderSummaryResponse(String id, Instant orderDate, String orderStatus, double amount,
                                   long quantity, PaymentMode paymentMode) {
}