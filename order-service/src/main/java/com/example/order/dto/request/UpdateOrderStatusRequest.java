package com.example.order.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

/**
 * Request DTO for updating order status
 */
public record UpdateOrderStatusRequest(
        @NotNull(message = "Status is required")
        @JsonProperty("status")
        String status,

        @Size(max = 1000, message = "Reason cannot exceed 1000 characters")
        @JsonProperty("reason")
        String reason
) {}
