package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response DTO for order status progression configuration.
 * This avoids Jackson serialization issues with Spring @ConfigurationProperties beans.
 */
public record OrderStatusProgressionConfigResponse(
        @JsonProperty("enabled")
        boolean enabled,

        @JsonProperty("checkInterval")
        long checkInterval,

        @JsonProperty("maxOrderAgeHours")
        int maxOrderAgeHours,

        @JsonProperty("batchSize")
        int batchSize,

        @JsonProperty("delays")
        DelaysResponse delays
) {

    public record DelaysResponse(
            @JsonProperty("unprocessedToProcessing")
            int unprocessedToProcessing,

            @JsonProperty("processingToProcessed")
            int processingToProcessed,

            @JsonProperty("processedToShipped")
            int processedToShipped
    ) {}
}
