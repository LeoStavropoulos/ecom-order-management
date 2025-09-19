package com.example.order.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Projection interfaces for optimized queries that return only required fields.
 * These projections improve performance by avoiding loading full entities when only specific fields are needed.
 */
public interface OrderProjections {

    /**
     * Summary projection for order list views
     */
    interface OrderSummaryProjection {
        UUID getOrderId();
        UUID getCustomerId();
        String getStatus();
        LocalDateTime getOrderDate();
        BigDecimal getTotalAmount();
        Integer getOrderLineCount();
    }

    /**
     * Analytics projection for revenue calculations
     */
    interface OrderRevenueProjection {
        UUID getOrderId();
        LocalDateTime getOrderDate();
        BigDecimal getTotalAmount();
        String getStatus();
    }

    /**
     * Customer order history projection
     */
    interface CustomerOrderProjection {
        UUID getOrderId();
        LocalDateTime getOrderDate();
        BigDecimal getTotalAmount();
        String getStatus();
        Integer getItemCount();
    }
}
