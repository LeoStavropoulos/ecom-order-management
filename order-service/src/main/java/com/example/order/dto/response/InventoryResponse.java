package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for Inventory entity.
 */
public record InventoryResponse(
        @JsonProperty("inventoryId")
        UUID inventoryId,

        @JsonProperty("productId")
        UUID productId,

        @JsonProperty("productName")
        String productName,

        @JsonProperty("sku")
        String sku,

        @JsonProperty("availableQuantity")
        Integer availableQuantity,

        @JsonProperty("reservedQuantity")
        Integer reservedQuantity,

        @JsonProperty("totalStock")
        Integer totalStock,

        @JsonProperty("minimumStockLevel")
        Integer minimumStockLevel,

        @JsonProperty("unitCost")
        BigDecimal unitCost,

        @JsonProperty("active")
        Boolean active,

        @JsonProperty("isBelowMinimum")
        Boolean isBelowMinimum,

        @JsonProperty("createdDate")
        LocalDateTime createdDate,

        @JsonProperty("lastModified")
        LocalDateTime lastModified
) {}
