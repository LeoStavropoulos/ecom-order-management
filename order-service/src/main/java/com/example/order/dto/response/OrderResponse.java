package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO for Order entity.
 * Provides complete order information for API responses.
 */
public record OrderResponse(
        @JsonProperty("orderId")
        UUID orderId,

        @JsonProperty("customerId")
        UUID customerId,

        @JsonProperty("status")
        String status,

        @JsonProperty("orderDate")
        LocalDateTime orderDate,

        @JsonProperty("lastModified")
        LocalDateTime lastModified,

        @JsonProperty("totalAmount")
        BigDecimal totalAmount,

        @JsonProperty("notes")
        String notes,

        @JsonProperty("orderLines")
        List<OrderLineResponse> orderLines,

        @JsonProperty("version")
        Long version
) {}
