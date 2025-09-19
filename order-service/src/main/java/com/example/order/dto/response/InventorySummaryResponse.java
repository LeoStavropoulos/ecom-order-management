package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Inventory summary DTO.
 */
public record InventorySummaryResponse(
        @JsonProperty("totalProducts")
        Long totalProducts,

        @JsonProperty("inStockProducts")
        Long inStockProducts,

        @JsonProperty("lowStockProducts")
        Long lowStockProducts,

        @JsonProperty("outOfStockProducts")
        Long outOfStockProducts,

        @JsonProperty("totalInventoryValue")
        BigDecimal totalInventoryValue,

        @JsonProperty("availableInventoryValue")
        BigDecimal availableInventoryValue
) {}
