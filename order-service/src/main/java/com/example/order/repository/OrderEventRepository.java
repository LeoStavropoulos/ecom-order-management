package com.example.order.repository;

import com.example.order.domain.entity.OrderEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository interface for OrderEvent entity supporting outbox pattern
 * and comprehensive audit trail queries for order lifecycle tracking.
 */
@Repository
public interface OrderEventRepository extends JpaRepository<OrderEvent, UUID> {

    /**
     * Find all events for a specific order (audit trail)
     */
    @Query("SELECT oe FROM OrderEvent oe WHERE oe.order.orderId = :orderId ORDER BY oe.eventDate DESC")
    List<OrderEvent> findByOrderIdOrderByEventDateDesc(@Param("orderId") UUID orderId);

    /**
     * Find events by order ID with pagination
     */
    @Query("SELECT oe FROM OrderEvent oe WHERE oe.order.orderId = :orderId ORDER BY oe.eventDate DESC")
    Page<OrderEvent> findByOrderId(@Param("orderId") UUID orderId, Pageable pageable);

    /**
     * Find unprocessed events for outbox pattern processing
     */
    @Query("""
            SELECT oe FROM OrderEvent oe 
            WHERE oe.processed = false 
            AND oe.retryCount < :maxRetries 
            ORDER BY oe.eventDate ASC
            """)
    List<OrderEvent> findUnprocessedEvents(@Param("maxRetries") Integer maxRetries);

    /**
     * Find events by type for specific analysis
     */
    @Query("SELECT oe FROM OrderEvent oe WHERE oe.eventType = :eventType ORDER BY oe.eventDate DESC")
    Page<OrderEvent> findByEventType(@Param("eventType") OrderEvent.OrderEventType eventType, Pageable pageable);

    /**
     * Find unpublished events for Kafka outbox pattern with concurrency control
     * Uses FOR UPDATE SKIP LOCKED to prevent multiple publishers from processing same events
     */
    @Query(value = """
            SELECT * FROM order_events oe 
            WHERE oe.published = false 
            AND oe.processed = true
            AND (oe.next_retry_at IS NULL OR oe.next_retry_at <= CURRENT_TIMESTAMP)
            AND oe.retry_count < :maxRetries
            ORDER BY oe.event_date ASC 
            LIMIT :pageSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OrderEvent> findUnpublishedEventsForUpdate(@Param("maxRetries") Integer maxRetries,
                                                    @Param("pageSize") Integer pageSize);

    /**
     * Find events ready for retry based on retry schedule
     */
    @Query("""
            SELECT oe FROM OrderEvent oe 
            WHERE oe.published = false 
            AND oe.processed = true
            AND oe.nextRetryAt IS NOT NULL 
            AND oe.nextRetryAt <= CURRENT_TIMESTAMP
            AND oe.retryCount < :maxRetries
            ORDER BY oe.nextRetryAt ASC
            """)
    List<OrderEvent> findEventsReadyForRetry(@Param("maxRetries") Integer maxRetries, Pageable pageable);

    /**
     * Find events that have exceeded max retry attempts (candidates for DLQ)
     */
    @Query("""
            SELECT oe FROM OrderEvent oe 
            WHERE oe.published = false 
            AND oe.processed = true
            AND oe.retryCount >= :maxRetries
            ORDER BY oe.eventDate ASC
            """)
    List<OrderEvent> findEventsExceededMaxRetries(@Param("maxRetries") Integer maxRetries, Pageable pageable);

    /**
     * Count events by type within date range
     */
    @Query("""
            SELECT COUNT(oe) FROM OrderEvent oe 
            WHERE oe.eventType = :eventType 
            AND oe.eventDate BETWEEN :startDate AND :endDate
            """)
    Long countByEventTypeAndDateRange(
            @Param("eventType") OrderEvent.OrderEventType eventType,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Count unprocessed events
     */
    @Query("SELECT COUNT(oe) FROM OrderEvent oe WHERE oe.processed = false")
    Long countUnprocessedEvents();

    /**
     * Count events with errors
     */
    @Query("SELECT COUNT(oe) FROM OrderEvent oe WHERE oe.errorMessage IS NOT NULL")
    Long countEventsWithErrors();

    /**
     * Count unpublished events
     */
    @Query("SELECT COUNT(oe) FROM OrderEvent oe WHERE oe.published = false AND oe.processed = true")
    Long countUnpublishedEvents();

    /**
     * Count events by status for monitoring
     */
    @Query("""
            SELECT 
                COUNT(CASE WHEN oe.processed = false THEN 1 END) as unprocessed,
                COUNT(CASE WHEN oe.processed = true AND oe.published = false THEN 1 END) as unpublished,
                COUNT(CASE WHEN oe.published = true THEN 1 END) as published,
                COUNT(CASE WHEN oe.retryCount >= :maxRetries THEN 1 END) as failed
            FROM OrderEvent oe
            """)
    Object[] getEventStatusCounts(@Param("maxRetries") Integer maxRetries);

    /**
     * Mark events as processed in batch
     */
    @Modifying
    @Query("""
            UPDATE OrderEvent oe 
            SET oe.processed = true, oe.processedDate = :processedDate 
            WHERE oe.eventId IN :eventIds
            """)
    int markEventsAsProcessed(@Param("eventIds") List<UUID> eventIds, @Param("processedDate") LocalDateTime processedDate);

    /**
     * Mark event as failed with error message
     */
    @Modifying
    @Query("""
            UPDATE OrderEvent oe 
            SET oe.processed = false, oe.errorMessage = :errorMessage, oe.retryCount = oe.retryCount + 1 
            WHERE oe.eventId = :eventId
            """)
    int markEventAsFailed(@Param("eventId") UUID eventId, @Param("errorMessage") String errorMessage);

    /**
     * Mark event as published (optimistic locking)
     */
    @Modifying
    @Query("""
            UPDATE OrderEvent oe 
            SET oe.published = true, 
                oe.publishedAt = CURRENT_TIMESTAMP,
                oe.errorMessage = null,
                oe.nextRetryAt = null
            WHERE oe.eventId = :eventId 
            AND oe.published = false
            """)
    int markAsPublished(@Param("eventId") UUID eventId);

    /**
     * Update retry information for failed publish attempt
     */
    @Modifying
    @Query("""
            UPDATE OrderEvent oe 
            SET oe.retryCount = :retryCount,
                oe.errorMessage = :errorMessage,
                oe.nextRetryAt = :nextRetryAt
            WHERE oe.eventId = :eventId
            """)
    int updateRetryInfo(@Param("eventId") UUID eventId,
                       @Param("retryCount") Integer retryCount,
                       @Param("errorMessage") String errorMessage,
                       @Param("nextRetryAt") LocalDateTime nextRetryAt);

    /**
     * Find recent events for monitoring dashboard
     */
    @Query("""
            SELECT oe FROM OrderEvent oe 
            WHERE oe.eventDate >= :sinceDate 
            ORDER BY oe.eventDate DESC
            """)
    List<OrderEvent> findRecentEvents(@Param("sinceDate") LocalDateTime sinceDate);

    /**
     * Find events by multiple event types
     */
    @Query("""
            SELECT oe FROM OrderEvent oe 
            WHERE oe.eventType IN :eventTypes 
            ORDER BY oe.eventDate DESC
            """)
    Page<OrderEvent> findByEventTypeIn(@Param("eventTypes") List<OrderEvent.OrderEventType> eventTypes, Pageable pageable);

    /**
     * Find events for a customer across all their orders
     */
    @Query("""
            SELECT oe FROM OrderEvent oe 
            WHERE oe.order.customerId = :customerId 
            ORDER BY oe.eventDate DESC
            """)
    Page<OrderEvent> findByCustomerId(@Param("customerId") UUID customerId, Pageable pageable);

    /**
     * Get event processing statistics
     */
    @Query("""
            SELECT 
                COUNT(CASE WHEN oe.processed = true THEN 1 END) as processedCount,
                COUNT(CASE WHEN oe.processed = false THEN 1 END) as unprocessedCount,
                COUNT(CASE WHEN oe.errorMessage IS NOT NULL THEN 1 END) as errorCount,
                AVG(oe.retryCount) as avgRetryCount
            FROM OrderEvent oe 
            WHERE oe.eventDate >= :sinceDate
            """)
    Object[] getEventProcessingStats(@Param("sinceDate") LocalDateTime sinceDate);

    /**
     * Delete old processed events (for cleanup)
     */
    @Modifying
    @Query("""
            DELETE FROM OrderEvent oe 
            WHERE oe.processed = true 
            AND oe.processedDate < :beforeDate
            """)
    int deleteOldProcessedEvents(@Param("beforeDate") LocalDateTime beforeDate);
}
