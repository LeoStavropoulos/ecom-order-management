package com.example.order.domain.exception;

/**
 * Base class for all order domain exceptions.
 * Provides a consistent exception hierarchy for business rule violations.
 */
public abstract class OrderDomainException extends RuntimeException {

    protected OrderDomainException(String message) {
        super(message);
    }

    protected OrderDomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
