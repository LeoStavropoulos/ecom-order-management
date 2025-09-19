package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Validation error details.
 */
public record ValidationErrorResponse(
        @JsonProperty("field")
        String field,

        @JsonProperty("rejectedValue")
        Object rejectedValue,

        @JsonProperty("message")
        String message
) {}
