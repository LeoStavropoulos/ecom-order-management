package com.example.order.service.impl;

import com.example.order.domain.entity.OrderEvent;
import com.example.order.repository.OrderEventRepository;
import com.example.order.service.EventProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementation of EventProcessingService for processing outbox events to ensure reliable event publishing.
 * This service implements the outbox pattern for eventual consistency.
 *
 * Transaction Management:
 * - Event processing operations use separate transactions for each event
 * - Batch operations are properly isolated
 * - Cleanup operations use dedicated transactions
 * - Async processing maintains transaction boundaries
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventProcessingServiceImpl implements EventProcessingService {

    private final OrderEventRepository orderEventRepository;
    private static final int MAX_RETRIES = 3;
    private static final int BATCH_SIZE = 100;

    /**
     * Processes unprocessed events from the outbox table.
     * Each event is processed in its own transaction to ensure isolation.
     */
    @Override
    @Scheduled(fixedDelay = 30000) // Run every 30 seconds
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void processUnprocessedEvents() {
        log.debug("Processing unprocessed events within transaction");

        List<OrderEvent> unprocessedEvents = orderEventRepository.findUnprocessedEvents(MAX_RETRIES);

        if (unprocessedEvents.isEmpty()) {
            return;
        }

        log.info("Found {} unprocessed events to process", unprocessedEvents.size());

        for (OrderEvent event : unprocessedEvents) {
            try {
                // Process each event in a separate transaction context
                processEventInTransaction(event);
                log.debug("Successfully processed event: {} within transaction", event.getEventId());
            } catch (Exception e) {
                // Mark failed events in separate transaction to avoid rollback of successful events
                markEventAsFailedInTransaction(event, e.getMessage());
                log.error("Failed to process event: {} - marked as failed in separate transaction", event.getEventId(), e);
            }
        }
    }

    /**
     * Processes a single event with proper transaction boundaries.
     * This method ensures that event processing and status updates are atomic.
     */
    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void processEventInTransaction(OrderEvent event) {
        // Process the event
        processEvent(event);

        // Mark as processed within the same transaction
        markEventAsProcessed(event);

        log.debug("Event {} processed and marked as completed within transaction", event.getEventId());
    }

    /**
     * Marks an event as failed in a separate transaction.
     * This ensures that failure marking doesn't interfere with other event processing.
     */
    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void markEventAsFailedInTransaction(OrderEvent event, String errorMessage) {
        markEventAsFailed(event, errorMessage);
        log.debug("Event {} marked as failed within separate transaction", event.getEventId());
    }

    /**
     * Processes a single event (placeholder for actual event publishing logic).
     * In a real implementation, this would publish to a message broker.
     */
    @Override
    @Async
    public void processEvent(OrderEvent event) {
        // Simulate event processing (e.g., publishing to Kafka, sending notifications)
        log.info("Processing event: {} of type: {}", event.getEventId(), event.getEventType());

        // Here you would implement actual event publishing logic:
        // - Publish to Kafka topic
        // - Send to notification service
        // - Update external systems
        // - etc.

        // For now, we'll just simulate processing delay
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Event processing interrupted", e);
        }
    }

    /**
     * Marks an event as successfully processed.
     * This method is called within an existing transaction.
     */
    @Override
    public void markEventAsProcessed(OrderEvent event) {
        event.markAsProcessed();
        orderEventRepository.save(event);
        log.debug("Event {} marked as processed", event.getEventId());
    }

    /**
     * Marks an event as failed with error details.
     * This method is called within an existing transaction.
     */
    @Override
    public void markEventAsFailed(OrderEvent event, String errorMessage) {
        event.markAsFailed(errorMessage, LocalDateTime.now().plusMinutes(5)); // Add retry delay
        orderEventRepository.save(event);
        log.debug("Event {} marked as failed with error: {}", event.getEventId(), errorMessage);
    }

    /**
     * Manually retry failed events with proper transaction management.
     * Each retry is processed in its own transaction.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void retryFailedEvents() {
        log.info("Manually retrying failed events within transaction");

        List<OrderEvent> failedEvents = orderEventRepository.findEventsReadyForRetry(MAX_RETRIES,
                                        org.springframework.data.domain.PageRequest.of(0, 50));

        for (OrderEvent event : failedEvents) {
            try {
                // Process each retry in a separate transaction
                processEventInTransaction(event);
                log.info("Successfully retried event: {} within transaction", event.getEventId());
            } catch (Exception e) {
                // Mark as failed in separate transaction
                markEventAsFailedInTransaction(event, e.getMessage());
                log.error("Retry failed for event: {} - marked as failed in separate transaction", event.getEventId(), e);
            }
        }
    }

    /**
     * Cleanup old processed events with dedicated transaction.
     * This operation runs in its own transaction for data consistency.
     */
    @Override
    @Scheduled(cron = "0 0 2 * * ?") // Run daily at 2 AM
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void cleanupOldProcessedEvents() {
        log.info("Starting cleanup of old processed events within transaction");

        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(30);
        int deletedCount = orderEventRepository.deleteOldProcessedEvents(cutoffDate);

        if (deletedCount > 0) {
            log.info("Cleaned up {} old processed events within transaction", deletedCount);
        } else {
            log.debug("No old processed events found for cleanup");
        }
    }

    /**
     * Get event processing statistics with read-only transaction.
     */
    @Override
    @Transactional(
        readOnly = true,
        isolation = Isolation.READ_COMMITTED
    )
    public EventProcessingStats getProcessingStats() {
        LocalDateTime last24Hours = LocalDateTime.now().minusHours(24);
        Object[] stats = orderEventRepository.getEventProcessingStats(last24Hours);

        return new EventProcessingStats(
            ((Number) stats[0]).longValue(), // processed count
            ((Number) stats[1]).longValue(), // unprocessed count
            ((Number) stats[2]).longValue(), // error count
            ((Number) stats[3]).doubleValue() // avg retry count
        );
    }
}
