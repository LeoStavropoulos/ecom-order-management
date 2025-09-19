package com.example.order.domain.entity;

/**
 * Order status enumeration representing the lifecycle of an order.
 * Follows a specific progression: UNPROCESSED → PROCESSING → PROCESSED → SHIPPED
 */
public enum OrderStatus {
    UNPROCESSED("Order created, awaiting processing"),
    PROCESSING("Order is being processed"),
    PROCESSED("Order processed, ready for shipment"),
    SHIPPED("Order has been shipped"),
    CANCELLED("Order has been cancelled");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Validates if transition from current status to target status is allowed
     */
    public boolean canTransitionTo(OrderStatus targetStatus) {
        return switch (this) {
            case UNPROCESSED -> targetStatus == PROCESSING || targetStatus == CANCELLED;
            case PROCESSING -> targetStatus == PROCESSED || targetStatus == CANCELLED;
            case PROCESSED -> targetStatus == SHIPPED || targetStatus == CANCELLED;
            case SHIPPED, CANCELLED -> false;
        };
    }
}
