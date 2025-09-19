package com.example.order.domain.exception;

import lombok.Getter;

import java.util.UUID;

/**
 * Exception thrown when an order is not found.
 */
@Getter
public class OrderNotFoundException extends OrderDomainException {

    private final UUID orderId;

    public OrderNotFoundException(String message) {
        super(message);
        this.orderId = null;
    }

    public OrderNotFoundException(String message, UUID orderId) {
        super(message);
        this.orderId = orderId;
    }

}
