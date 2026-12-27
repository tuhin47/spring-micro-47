package me.tuhin47.orderservice.payload.response;

import java.io.Serializable;

public record OrderLineResponse(String productId, String productName, long quantity, double unitPrice, double lineTotal)
    implements Serializable {
}