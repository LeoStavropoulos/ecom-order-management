package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for order line items.
 */
public record OrderLineResponse(
        @JsonProperty("orderLineId")
        UUID orderLineId,

        @JsonProperty("productId")
        UUID productId,

        @JsonProperty("productName")
        String productName,

        @JsonProperty("quantity")
        Integer quantity,

        @JsonProperty("unitPrice")
        BigDecimal unitPrice,

        @JsonProperty("lineTotal")
        BigDecimal lineTotal,

        @JsonProperty("createdDate")
        LocalDateTime createdDate
) {}
