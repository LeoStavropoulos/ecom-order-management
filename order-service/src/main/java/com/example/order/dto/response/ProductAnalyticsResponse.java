package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Product analytics DTO.
 */
public record ProductAnalyticsResponse(
        @JsonProperty("productId")
        UUID productId,

        @JsonProperty("productName")
        String productName,

        @JsonProperty("totalQuantitySold")
        Long totalQuantitySold,

        @JsonProperty("totalRevenue")
        BigDecimal totalRevenue,

        @JsonProperty("orderCount")
        Long orderCount,

        @JsonProperty("averageQuantityPerOrder")
        Double averageQuantityPerOrder,

        @JsonProperty("lastOrderDate")
        LocalDateTime lastOrderDate
) {}
