package com.example.order.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for Order Event entity (audit trail).
 */
public record OrderEventResponse(
        @JsonProperty("eventId")
        UUID eventId,

        @JsonProperty("orderId")
        UUID orderId,

        @JsonProperty("eventType")
        String eventType,

        @JsonProperty("eventDate")
        LocalDateTime eventDate,

        @JsonProperty("description")
        String description,

        @JsonProperty("userId")
        UUID userId,

        @JsonProperty("userName")
        String userName,

        @JsonProperty("processed")
        Boolean processed,

        @JsonProperty("processedDate")
        LocalDateTime processedDate
) {}
