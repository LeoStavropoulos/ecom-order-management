package com.example.order.service.impl;

import com.example.order.domain.entity.OrderEvent;
import com.example.order.domain.entity.OrderEventDlq;
import com.example.order.domain.event.OrderEventDto;
import com.example.order.repository.OrderEventDlqRepository;
import com.example.order.repository.OrderEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * OutboxPublisher component that periodically polls unpublished events from the order_events table
 * and publishes them to Kafka topics with retry logic and DLQ handling.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "outbox.publisher.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxPublisher {

    private final KafkaTemplate<String, OrderEventDto> kafkaTemplate;
    private final OrderEventRepository orderEventRepository;
    private final OrderEventDlqRepository dlqRepository;

    @Value("${outbox.publisher.page-size:100}")
    private Integer pageSize;

    @Value("${outbox.publisher.max-retry-attempts:5}")
    private Integer maxRetryAttempts;

    @Value("${outbox.publisher.retry-backoff-multiplier:2.0}")
    private Double retryBackoffMultiplier;

    @Value("${outbox.publisher.initial-retry-delay:1000}")
    private Long initialRetryDelay;

    @Value("${outbox.publisher.max-retry-delay:60000}")
    private Long maxRetryDelay;

    @Value("${outbox.publisher.topics.order-events:order-events}")
    private String orderEventsTopic;

    @Value("${outbox.publisher.topics.dlq:order-events-dlq}")
    private String dlqTopic;

    /**
     * Scheduled method that polls for unpublished events and publishes them to Kafka
     */
    @Scheduled(fixedDelayString = "${outbox.publisher.polling-interval:5000}")
    public void publishPendingEvents() {
        try {
            log.debug("Starting outbox publisher polling cycle");

            List<OrderEvent> unpublishedEvents = findUnpublishedEvents();

            if (unpublishedEvents.isEmpty()) {
                log.debug("No unpublished events found");
                return;
            }

            log.info("Found {} unpublished events to process", unpublishedEvents.size());

            for (OrderEvent event : unpublishedEvents) {
                processEvent(event);
            }

            // Handle events that exceeded max retries
            handleFailedEvents();

        } catch (Exception e) {
            log.error("Error during outbox publisher polling cycle", e);
        }
    }

    /**
     * Finds unpublished events using FOR UPDATE SKIP LOCKED for concurrency control
     */
    @Transactional(readOnly = true)
    protected List<OrderEvent> findUnpublishedEvents() {
        return orderEventRepository.findUnpublishedEventsForUpdate(maxRetryAttempts, pageSize);
    }

    /**
     * Processes a single event - publishes to Kafka and handles success/failure
     */
    @Transactional
    protected void processEvent(OrderEvent event) {
        String correlationId = generateCorrelationId(event);

        try {
            log.debug("Processing event {} with correlation ID {}", event.getEventId(), correlationId);

            // Update correlation ID and topic info
            event.setCorrelationId(correlationId);
            event.setTopicName(orderEventsTopic);
            event.setPartitionKey(event.getKafkaPartitionKey());

            // Create DTO for Kafka message
            OrderEventDto eventDto = OrderEventDto.fromEntity(event);

            // Publish to Kafka
            CompletableFuture<SendResult<String, OrderEventDto>> future = kafkaTemplate.send(
                orderEventsTopic,
                event.getKafkaPartitionKey(),
                eventDto
            );

            // Handle success
            future.whenComplete((result, throwable) -> {
                if (throwable == null) {
                    handlePublishSuccess(event, result);
                } else {
                    handlePublishFailure(event, throwable);
                }
            });

        } catch (Exception e) {
            log.error("Error processing event {} with correlation ID {}",
                     event.getEventId(), correlationId, e);
            handlePublishFailure(event, e);
        }
    }

    /**
     * Handles successful publication to Kafka
     */
    @Transactional
    protected void handlePublishSuccess(OrderEvent event, SendResult<String, OrderEventDto> result) {
        try {
            event.markAsPublished();
            orderEventRepository.save(event);

            log.info("Successfully published event {} to topic {} partition {} offset {}",
                    event.getEventId(),
                    result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());

        } catch (Exception e) {
            log.error("Error marking event {} as published", event.getEventId(), e);
        }
    }

    /**
     * Handles failed publication with exponential backoff retry logic
     */
    @Transactional
    protected void handlePublishFailure(OrderEvent event, Throwable throwable) {
        try {
            String errorMessage = throwable.getMessage();
            if (errorMessage != null && errorMessage.length() > 500) {
                errorMessage = errorMessage.substring(0, 500);
            }

            LocalDateTime nextRetryTime = calculateNextRetryTime(event.getRetryCount());
            event.markAsFailed(errorMessage, nextRetryTime);
            orderEventRepository.save(event);

            log.warn("Failed to publish event {} (attempt {}). Next retry at: {}. Error: {}",
                    event.getEventId(),
                    event.getRetryCount(),
                    nextRetryTime,
                    errorMessage);

        } catch (Exception e) {
            log.error("Error handling publish failure for event {}", event.getEventId(), e);
        }
    }

    /**
     * Handles events that have exceeded maximum retry attempts by moving them to DLQ
     */
    @Transactional
    protected void handleFailedEvents() {
        try {
            List<OrderEvent> failedEvents = orderEventRepository.findEventsExceededMaxRetries(
                maxRetryAttempts,
                org.springframework.data.domain.PageRequest.of(0, pageSize)
            );

            for (OrderEvent event : failedEvents) {
                moveEventToDlq(event);
            }

        } catch (Exception e) {
            log.error("Error handling failed events", e);
        }
    }

    /**
     * Moves a failed event to the dead letter queue
     */
    @Transactional
    protected void moveEventToDlq(OrderEvent event) {
        try {
            // Create DLQ entry
            OrderEventDlq dlqEntry = OrderEventDlq.fromOrderEvent(event, event.getErrorMessage());
            dlqRepository.save(dlqEntry);

            // Optionally publish to DLQ topic
            publishToDlqTopic(event, dlqEntry);

            // Mark original event as processed to stop further processing
            event.markAsProcessed();
            orderEventRepository.save(event);

            log.error("Moved event {} to DLQ after {} failed attempts. DLQ ID: {}",
                     event.getEventId(), event.getRetryCount(), dlqEntry.getDlqId());

        } catch (Exception e) {
            log.error("Error moving event {} to DLQ", event.getEventId(), e);
        }
    }

    /**
     * Publishes failed event to DLQ Kafka topic for external monitoring
     */
    protected void publishToDlqTopic(OrderEvent originalEvent, OrderEventDlq dlqEntry) {
        try {
            OrderEventDto dlqEventDto = OrderEventDto.builder()
                    .eventId(dlqEntry.getDlqId())
                    .orderId(dlqEntry.getOrderId())
                    .eventType("DLQ_" + dlqEntry.getEventType().name())
                    .eventData(dlqEntry.getEventData())
                    .description("Event moved to DLQ after " + dlqEntry.getRetryCount() + " failed attempts")
                    .correlationId(dlqEntry.getCorrelationId())
                    .eventDate(originalEvent.getEventDate())
                    .publishedAt(LocalDateTime.now())
                    .build();

            kafkaTemplate.send(dlqTopic, dlqEntry.getPartitionKey(), dlqEventDto);

            log.info("Published DLQ event {} to topic {}", dlqEntry.getDlqId(), dlqTopic);

        } catch (Exception e) {
            log.error("Error publishing event {} to DLQ topic", dlqEntry.getDlqId(), e);
        }
    }

    /**
     * Calculates next retry time using exponential backoff
     */
    protected LocalDateTime calculateNextRetryTime(int currentRetryCount) {
        long delayMs = Math.min(
            (long) (initialRetryDelay * Math.pow(retryBackoffMultiplier, currentRetryCount)),
            maxRetryDelay
        );

        return LocalDateTime.now().plusNanos(delayMs * 1_000_000);
    }

    /**
     * Generates correlation ID for tracking events across service boundaries
     */
    protected String generateCorrelationId(OrderEvent event) {
        return String.format("order-event-%s-%s",
                           event.getEventId().toString().substring(0, 8),
                           UUID.randomUUID().toString().substring(0, 8));
    }

    /**
     * Gets current outbox publisher statistics for monitoring
     */
    public OutboxPublisherStats getStats() {
        try {
            Long unpublishedCount = orderEventRepository.countUnpublishedEvents();
            Long dlqCount = dlqRepository.countUnresolved();

            return OutboxPublisherStats.builder()
                    .unpublishedEventsCount(unpublishedCount != null ? unpublishedCount : 0L)
                    .dlqEventsCount(dlqCount != null ? dlqCount : 0L)
                    .maxRetryAttempts(maxRetryAttempts)
                    .pageSize(pageSize)
                    .enabled(true)
                    .build();

        } catch (Exception e) {
            log.error("Error getting outbox publisher stats", e);
            return OutboxPublisherStats.builder()
                    .unpublishedEventsCount(0L)
                    .dlqEventsCount(0L)
                    .maxRetryAttempts(maxRetryAttempts)
                    .pageSize(pageSize)
                    .enabled(true)
                    .build();
        }
    }

    /**
     * Statistics DTO for monitoring outbox publisher
     */
    @lombok.Data
    @lombok.Builder
    public static class OutboxPublisherStats {
        private Long unpublishedEventsCount;
        private Long dlqEventsCount;
        private Integer maxRetryAttempts;
        private Integer pageSize;
        private Boolean enabled;
    }
}
