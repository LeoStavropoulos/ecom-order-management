package com.example.order.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Request DTO for filtering orders with various criteria.
 * Supports pagination and complex filtering scenarios.
 */
public record OrderFilterRequest(
        @JsonProperty("customerId")
        UUID customerId,

        @JsonProperty("statuses")
        List<String> statuses,

        @JsonProperty("startDate")
        LocalDateTime startDate,

        @JsonProperty("endDate")
        LocalDateTime endDate,

        @DecimalMin(value = "0.0", message = "Minimum amount must be non-negative")
        @JsonProperty("minAmount")
        BigDecimal minAmount,

        @DecimalMin(value = "0.0", message = "Maximum amount must be non-negative")
        @JsonProperty("maxAmount")
        BigDecimal maxAmount,

        @Size(max = 100, message = "Search term cannot exceed 100 characters")
        @JsonProperty("searchTerm")
        String searchTerm,

        @Min(value = 0, message = "Page number must be non-negative")
        @JsonProperty("page")
        Integer page,

        @Min(value = 1, message = "Page size must be at least 1")
        @Max(value = 100, message = "Page size cannot exceed 100")
        @JsonProperty("size")
        Integer size,

        @JsonProperty("sortBy")
        String sortBy,

        @Pattern(regexp = "ASC|DESC", message = "Sort direction must be ASC or DESC")
        @JsonProperty("sortDirection")
        String sortDirection
) {
    public OrderFilterRequest {
        // Set defaults
        page = page != null ? page : 0;
        size = size != null ? size : 20;
        sortBy = sortBy != null ? sortBy : "orderDate";
        sortDirection = sortDirection != null ? sortDirection : "DESC";
    }
}
