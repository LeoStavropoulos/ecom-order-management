package com.example.order.service;

import com.example.order.domain.entity.OrderEvent;

/**
 * Contract for processing outbox events to ensure reliable event publishing.
 * This service implements the outbox pattern for eventual consistency.
 */
public interface EventProcessingService {

    /**
     * Processes unprocessed events from the outbox table.
     * This method is scheduled to run periodically to ensure events are eventually published.
     */
    void processUnprocessedEvents();

    /**
     * Processes a single event (placeholder for actual event publishing logic).
     * In a real implementation, this would publish to a message broker.
     *
     * @param event The event to process
     */
    void processEvent(OrderEvent event);

    /**
     * Marks an event as successfully processed.
     *
     * @param event The event to mark as processed
     */
    void markEventAsProcessed(OrderEvent event);

    /**
     * Marks an event as failed with error details.
     *
     * @param event The event to mark as failed
     * @param errorMessage The error message
     */
    void markEventAsFailed(OrderEvent event, String errorMessage);

    /**
     * Manually retry failed events (can be called via admin endpoint).
     */
    void retryFailedEvents();

    /**
     * Cleanup old processed events (for maintenance).
     */
    void cleanupOldProcessedEvents();

    /**
     * Get event processing statistics.
     *
     * @return Event processing statistics
     */
    EventProcessingStats getProcessingStats();

    /**
     * Statistics record for event processing metrics.
     */
    record EventProcessingStats(
        long processedCount,
        long unprocessedCount,
        long errorCount,
        double avgRetryCount
    ) {}
}
