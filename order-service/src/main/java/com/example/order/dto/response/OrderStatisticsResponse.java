package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Analytics and statistics DTOs for business intelligence.
 */
public record OrderStatisticsResponse(
        @JsonProperty("totalOrders")
        Long totalOrders,

        @JsonProperty("totalRevenue")
        BigDecimal totalRevenue,

        @JsonProperty("averageOrderValue")
        BigDecimal averageOrderValue,

        @JsonProperty("completedOrders")
        Long completedOrders,

        @JsonProperty("pendingOrders")
        Long pendingOrders,

        @JsonProperty("cancelledOrders")
        Long cancelledOrders,

        @JsonProperty("periodStart")
        LocalDateTime periodStart,

        @JsonProperty("periodEnd")
        LocalDateTime periodEnd
) {}
