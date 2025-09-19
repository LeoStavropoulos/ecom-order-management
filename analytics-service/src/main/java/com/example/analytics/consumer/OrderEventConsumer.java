package com.example.analytics.consumer;

import com.example.analytics.service.AnalyticsService;
import com.example.common.event.OrderCreatedEvent;
import com.example.common.event.OrderProcessedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class OrderEventConsumer {

    private static final Logger logger = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final AnalyticsService analyticsService;

    public OrderEventConsumer(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @KafkaListener(topics = "order-events", groupId = "analytics-service-group")
    public void handleOrderEvent(@Payload Object event,
                                @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                                @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                                @Header(KafkaHeaders.OFFSET) long offset,
                                @Header(value = "correlationId", required = false) String correlationId,
                                Acknowledgment acknowledgment) {

        // Set correlation ID for logging
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }
        MDC.put("correlationId", correlationId);

        try {
            logger.info("Received event from topic: {}, partition: {}, offset: {}, event type: {}",
                       topic, partition, offset, event.getClass().getSimpleName());

            if (event instanceof OrderCreatedEvent) {
                analyticsService.processOrderCreatedEvent((OrderCreatedEvent) event);
            } else if (event instanceof OrderProcessedEvent) {
                analyticsService.processOrderProcessedEvent((OrderProcessedEvent) event);
            } else {
                logger.warn("Unknown event type received: {}", event.getClass().getSimpleName());
            }

            acknowledgment.acknowledge();
            logger.info("Successfully processed event: {}", event.getClass().getSimpleName());

        } catch (Exception e) {
            logger.error("Error processing event: {}", event.getClass().getSimpleName(), e);
            // In production, you might want to send to a dead letter topic
            acknowledgment.acknowledge(); // Acknowledge to avoid infinite retries
        } finally {
            MDC.clear();
        }
    }
}
