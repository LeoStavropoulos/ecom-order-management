package com.example.order.domain.exception;

import lombok.Getter;

import java.util.UUID;

/**
 * Exception thrown when inventory operations fail due to insufficient stock.
 */
@Getter
public class InsufficientInventoryException extends OrderDomainException {

    private final UUID productId;
    private final Integer requestedQuantity;
    private final Integer availableQuantity;

    public InsufficientInventoryException(UUID productId, Integer requestedQuantity, Integer availableQuantity) {
        super(String.format("Insufficient inventory for product %s. Requested: %d, Available: %d",
              productId, requestedQuantity, availableQuantity));
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
        this.availableQuantity = availableQuantity;
    }

}
