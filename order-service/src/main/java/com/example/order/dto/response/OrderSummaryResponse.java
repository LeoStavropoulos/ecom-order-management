package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Summary response DTO for Order entity (for list views).
 */
public record OrderSummaryResponse(
        @JsonProperty("orderId")
        UUID orderId,

        @JsonProperty("customerId")
        UUID customerId,

        @JsonProperty("status")
        String status,

        @JsonProperty("orderDate")
        LocalDateTime orderDate,

        @JsonProperty("totalAmount")
        BigDecimal totalAmount,

        @JsonProperty("itemCount")
        Integer itemCount
) {}
