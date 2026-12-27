package me.tuhin47.orderservice.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderLineData implements Serializable {

    private String productId;
    private String productName;
    private long quantity;
    private double unitPrice;
}