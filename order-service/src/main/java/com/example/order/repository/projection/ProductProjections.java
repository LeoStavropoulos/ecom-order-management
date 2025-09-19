package com.example.order.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Product analytics projections
 */
public interface ProductProjections {

    /**
     * Product sales summary projection
     */
    interface ProductSalesProjection {
        UUID getProductId();
        String getProductName();
        Long getTotalQuantity();
        BigDecimal getTotalRevenue();
        Long getOrderCount();
        LocalDateTime getLastOrderDate();
    }

    /**
     * Top selling products projection
     */
    interface TopSellingProductProjection {
        UUID getProductId();
        String getProductName();
        Long getTotalQuantity();
        BigDecimal getTotalRevenue();
    }
}
