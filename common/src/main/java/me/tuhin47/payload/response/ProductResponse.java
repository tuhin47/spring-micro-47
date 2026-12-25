package me.tuhin47.payload.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for {@link me.tuhin47.productservice.domain.entity.Product}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse implements BaseResponse {

    String id;
    String productName;
    double price;
    double discount;
    long quantity;
    String productType;
}