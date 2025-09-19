package com.example.order.domain.exception;

import lombok.Getter;

import java.util.UUID;

/**
 * Exception thrown when attempting to perform operations on orders
 * that violate business rules or constraints.
 */
@Getter
public class InvalidOrderOperationException extends OrderDomainException {

    private final UUID orderId;

    public InvalidOrderOperationException(String message, UUID orderId) {
        super(message);
        this.orderId = orderId;
    }

    public InvalidOrderOperationException(String message, UUID orderId, Throwable cause) {
        super(message, cause);
        this.orderId = orderId;
    }

}
