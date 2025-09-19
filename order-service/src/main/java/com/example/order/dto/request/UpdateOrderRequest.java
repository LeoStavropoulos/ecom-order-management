package com.example.order.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Request DTO for updating an existing order.
 * Only allows modification of certain fields based on business rules.
 */
public record UpdateOrderRequest(
        @Valid
        @JsonProperty("orderLines")
        List<UpdateOrderLineRequest> orderLines,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        @JsonProperty("notes")
        String notes
) {}
