package com.example.order.repository.projection;

import java.util.UUID;

/**
 * Inventory projections
 */
public interface InventoryProjections {

    /**
     * Inventory summary projection
     */
    interface InventoryStockProjection {
        UUID getInventoryId();
        UUID getProductId();
        String getProductName();
        String getSku();
        Integer getAvailableQuantity();
        Integer getReservedQuantity();
        Integer getMinimumStockLevel();
        Boolean getActive();
    }
}
