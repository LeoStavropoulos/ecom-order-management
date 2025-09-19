package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Error response DTO for API error handling.
 */
public record ErrorResponse(
        @JsonProperty("timestamp")
        LocalDateTime timestamp,

        @JsonProperty("status")
        int status,

        @JsonProperty("error")
        String error,

        @JsonProperty("message")
        String message,

        @JsonProperty("path")
        String path,

        @JsonProperty("details")
        List<String> details
) {}
