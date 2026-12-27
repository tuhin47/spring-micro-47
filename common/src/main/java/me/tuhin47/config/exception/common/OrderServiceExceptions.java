package me.tuhin47.config.exception.common;

import me.tuhin47.config.exception.apierror.EntityNotFoundException;
import me.tuhin47.config.exception.apierror.CustomException;
import org.springframework.http.HttpStatus;

import java.util.function.Function;
import java.util.function.Supplier;

public class OrderServiceExceptions {
    public static final Function<String, RuntimeException> ORDER_NOT_FOUND = id -> new EntityNotFoundException("Order", "id", id);
    public static final Supplier<RuntimeException> INVALID_ORDER = () -> new CustomException("An order must contain items and a payment mode", "INVALID_ORDER", HttpStatus.BAD_REQUEST.value());
    public static final Supplier<RuntimeException> INVALID_ORDER_LINE = () -> new CustomException("Order line requires a product ID and positive quantity", "INVALID_ORDER_LINE", HttpStatus.BAD_REQUEST.value());
    public static final Supplier<RuntimeException> INVALID_PRODUCT_PRICE = () -> new CustomException("Product price is invalid", "INVALID_PRODUCT_PRICE", HttpStatus.FAILED_DEPENDENCY.value());
    public static final Supplier<RuntimeException> INVALID_ORDER_PAGE = () -> new CustomException("Invalid order page request", "INVALID_ORDER_PAGE", HttpStatus.BAD_REQUEST.value());

}
