package com.example.order.repository;

import com.example.order.domain.entity.OrderEventDlq;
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
 * Repository interface for OrderEventDlq entity for managing failed events
 */
@Repository
public interface OrderEventDlqRepository extends JpaRepository<OrderEventDlq, UUID> {

    /**
     * Find all unresolved DLQ entries
     */
    @Query("SELECT dlq FROM OrderEventDlq dlq WHERE dlq.resolved = false ORDER BY dlq.createdAt ASC")
    Page<OrderEventDlq> findUnresolved(Pageable pageable);

    /**
     * Find DLQ entries by order ID
     */
    @Query("SELECT dlq FROM OrderEventDlq dlq WHERE dlq.orderId = :orderId ORDER BY dlq.createdAt DESC")
    List<OrderEventDlq> findByOrderId(@Param("orderId") UUID orderId);

    /**
     * Find DLQ entries by event type
     */
    @Query("SELECT dlq FROM OrderEventDlq dlq WHERE dlq.eventType = :eventType ORDER BY dlq.createdAt DESC")
    Page<OrderEventDlq> findByEventType(@Param("eventType") OrderEvent.OrderEventType eventType, Pageable pageable);

    /**
     * Count unresolved DLQ entries
     */
    @Query("SELECT COUNT(dlq) FROM OrderEventDlq dlq WHERE dlq.resolved = false")
    Long countUnresolved();

    /**
     * Find DLQ entries created within date range
     */
    @Query("""
            SELECT dlq FROM OrderEventDlq dlq 
            WHERE dlq.createdAt BETWEEN :startDate AND :endDate 
            ORDER BY dlq.createdAt DESC
            """)
    Page<OrderEventDlq> findByCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                              @Param("endDate") LocalDateTime endDate,
                                              Pageable pageable);

    /**
     * Mark DLQ entry as resolved
     */
    @Modifying
    @Query("""
            UPDATE OrderEventDlq dlq 
            SET dlq.resolved = true, 
                dlq.resolvedAt = CURRENT_TIMESTAMP,
                dlq.resolvedBy = :resolvedBy,
                dlq.resolutionNotes = :notes
            WHERE dlq.dlqId = :dlqId
            """)
    int markAsResolved(@Param("dlqId") UUID dlqId,
                      @Param("resolvedBy") String resolvedBy,
                      @Param("notes") String notes);

    /**
     * Get DLQ statistics
     */
    @Query("""
            SELECT 
                COUNT(dlq) as totalCount,
                COUNT(CASE WHEN dlq.resolved = false THEN 1 END) as unresolvedCount,
                COUNT(CASE WHEN dlq.resolved = true THEN 1 END) as resolvedCount
            FROM OrderEventDlq dlq 
            WHERE dlq.createdAt >= :sinceDate
            """)
    Object[] getDlqStats(@Param("sinceDate") LocalDateTime sinceDate);
}
