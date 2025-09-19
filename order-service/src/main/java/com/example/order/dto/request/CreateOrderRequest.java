package com.example.order.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.UUID;

/**
 * Request DTO for creating a new order.
 * Uses Record for immutability and clean API design.
 */
public record CreateOrderRequest(
        @NotNull(message = "Customer ID is required")
        @JsonProperty("customerId")
        UUID customerId,

        @NotEmpty(message = "Order must contain at least one item")
        @Valid
        @JsonProperty("orderLines")
        List<CreateOrderLineRequest> orderLines,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        @JsonProperty("notes")
        String notes
) {}
