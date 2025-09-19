package com.example.order.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when attempting invalid order status transitions.
 */
public class InvalidOrderStatusTransitionException extends InvalidOrderOperationException {

    public InvalidOrderStatusTransitionException(String message, UUID orderId) {
        super(message, orderId);
    }
}
