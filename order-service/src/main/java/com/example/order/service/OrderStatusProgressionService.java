package com.example.order.service;

import com.example.order.domain.entity.OrderStatus;

import java.util.List;
import java.util.UUID;

/**
 * Service contract for automatic order status progression.
 * Handles scheduled progression of orders through their lifecycle stages.
 */
public interface OrderStatusProgressionService {

    /**
     * Processes orders for automatic status progression.
     * This method is called by the scheduler at configured intervals.
     */
    void processStatusProgression();

    /**
     * Progresses orders from UNPROCESSED to PROCESSING status.
     * Includes inventory validation before progression.
     */
    void progressUnprocessedOrders();

    /**
     * Progresses orders from PROCESSING to PROCESSED status.
     */
    void progressProcessingOrders();

    /**
     * Progresses orders from PROCESSED to SHIPPED status.
     */
    void progressProcessedOrders();

    /**
     * Manually triggers status progression for a specific order.
     *
     * @param orderId The order ID to progress
     * @return true if the order was progressed, false otherwise
     */
    boolean progressOrder(UUID orderId);

    /**
     * Gets statistics about automatic status progression.
     *
     * @return progression statistics
     */
    StatusProgressionStats getProgressionStats();

    /**
     * Statistics record for status progression monitoring.
     */
    record StatusProgressionStats(
        long totalProcessed,
        long unprocessedToProcessing,
        long processingToProcessed,
        long processedToShipped,
        long errors
    ) {}
}
