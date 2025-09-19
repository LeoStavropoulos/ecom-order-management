package com.example.order.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

/**
 * Request DTO for inventory filtering and search.
 */
public record InventoryFilterRequest(
        @Size(max = 100, message = "Search term cannot exceed 100 characters")
        @JsonProperty("searchTerm")
        String searchTerm,

        @JsonProperty("lowStockOnly")
        Boolean lowStockOnly,

        @JsonProperty("outOfStockOnly")
        Boolean outOfStockOnly,

        @JsonProperty("activeOnly")
        Boolean activeOnly,

        @Min(value = 0, message = "Minimum quantity must be non-negative")
        @JsonProperty("minQuantity")
        Integer minQuantity,

        @Min(value = 0, message = "Maximum quantity must be non-negative")
        @JsonProperty("maxQuantity")
        Integer maxQuantity,

        @Min(value = 0, message = "Page number must be non-negative")
        @JsonProperty("page")
        Integer page,

        @Min(value = 1, message = "Page size must be at least 1")
        @Max(value = 100, message = "Page size cannot exceed 100")
        @JsonProperty("size")
        Integer size
) {
    public InventoryFilterRequest {
        // Set defaults
        page = page != null ? page : 0;
        size = size != null ? size : 20;
        activeOnly = activeOnly != null ? activeOnly : true;
        lowStockOnly = lowStockOnly != null ? lowStockOnly : false;
        outOfStockOnly = outOfStockOnly != null ? outOfStockOnly : false;
    }
}
