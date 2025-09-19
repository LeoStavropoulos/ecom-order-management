package com.example.order.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request DTO for updating order line items.
 */
public record UpdateOrderLineRequest(
        @JsonProperty("orderLineId")
        UUID orderLineId, // null for new lines

        @NotNull(message = "Product ID is required")
        @JsonProperty("productId")
        UUID productId,

        @NotBlank(message = "Product name is required")
        @Size(max = 255, message = "Product name cannot exceed 255 characters")
        @JsonProperty("productName")
        String productName,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @JsonProperty("quantity")
        Integer quantity,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.01", message = "Unit price must be greater than 0")
        @Digits(integer = 8, fraction = 2, message = "Invalid price format")
        @JsonProperty("unitPrice")
        BigDecimal unitPrice
) {}
