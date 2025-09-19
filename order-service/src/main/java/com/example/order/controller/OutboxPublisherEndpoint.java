package com.example.order.controller;

import com.example.order.service.impl.OutboxPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Actuator endpoint for monitoring outbox publisher status
 */
@Component
@Endpoint(id = "outboxpublisher")
@RequiredArgsConstructor
public class OutboxPublisherEndpoint {

    private final OutboxPublisher outboxPublisher;

    @ReadOperation
    public Map<String, Object> outboxPublisherStats() {
        OutboxPublisher.OutboxPublisherStats stats = outboxPublisher.getStats();

        return Map.of(
            "enabled", stats.getEnabled(),
            "unpublishedEventsCount", stats.getUnpublishedEventsCount(),
            "dlqEventsCount", stats.getDlqEventsCount(),
            "maxRetryAttempts", stats.getMaxRetryAttempts(),
            "pageSize", stats.getPageSize()
        );
    }
}
