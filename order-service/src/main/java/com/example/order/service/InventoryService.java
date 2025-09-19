package com.example.order.service;

import com.example.order.dto.request.InventoryFilterRequest;
import com.example.order.dto.response.InventoryResponse;
import com.example.order.dto.response.PageResponse;

import java.util.UUID;

/**
 * Contract for inventory management operations.
 * Supports the OrderService with inventory validation and stock management.
 */
public interface InventoryService {

    /**
     * Retrieves inventory information for a specific product.
     *
     * @param productId The product ID
     * @return Inventory response or null if not found
     */
    InventoryResponse getInventoryByProductId(UUID productId);

    /**
     * Lists inventory items with filtering and pagination.
     *
     * @param filterRequest Filter criteria
     * @return Paginated inventory list
     */
    PageResponse<InventoryResponse> listInventory(InventoryFilterRequest filterRequest);

    /**
     * Checks if sufficient stock is available for a product.
     *
     * @param productId Product ID
     * @param requiredQuantity Required quantity
     * @return true if sufficient stock is available
     */
    boolean isStockAvailable(UUID productId, Integer requiredQuantity);

    /**
     * Gets current available quantity for a product.
     *
     * @param productId Product ID
     * @return Available quantity or 0 if product not found
     */
    Integer getAvailableQuantity(UUID productId);
}
