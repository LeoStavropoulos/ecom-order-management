package com.example.order.repository.enhanced;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderStatus;
import com.example.order.repository.projection.OrderProjections;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Enhanced repository with projection queries for better DTO support.
 * These methods return only the fields needed for specific DTOs, improving performance.
 */
@Repository
public interface OrderProjectionRepository extends JpaRepository<Order, UUID> {

    /**
     * Get order summaries for list views (optimized projection)
     */
    @Query("""
            SELECT o.orderId as orderId, o.customerId as customerId, 
                   o.status as status, o.orderDate as orderDate, 
                   o.totalAmount as totalAmount, SIZE(o.orderLines) as orderLineCount
            FROM Order o 
            WHERE o.deleted = false 
            ORDER BY o.orderDate DESC
            """)
    Page<OrderProjections.OrderSummaryProjection> findOrderSummaries(Pageable pageable);

    /**
     * Get order summaries for specific customer
     */
    @Query("""
            SELECT o.orderId as orderId, o.customerId as customerId, 
                   o.status as status, o.orderDate as orderDate, 
                   o.totalAmount as totalAmount, SIZE(o.orderLines) as orderLineCount
            FROM Order o 
            WHERE o.customerId = :customerId AND o.deleted = false 
            ORDER BY o.orderDate DESC
            """)
    Page<OrderProjections.CustomerOrderProjection> findCustomerOrderSummaries(
            @Param("customerId") UUID customerId, Pageable pageable);

    /**
     * Get revenue data for analytics
     */
    @Query("""
            SELECT o.orderId as orderId, o.orderDate as orderDate, 
                   o.totalAmount as totalAmount, o.status as status
            FROM Order o 
            WHERE o.orderDate BETWEEN :startDate AND :endDate 
            AND o.status IN ('PROCESSED', 'SHIPPED') 
            AND o.deleted = false
            """)
    List<OrderProjections.OrderRevenueProjection> findRevenueData(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Find orders by status with summary projection
     */
    @Query("""
            SELECT o.orderId as orderId, o.customerId as customerId, 
                   o.status as status, o.orderDate as orderDate, 
                   o.totalAmount as totalAmount, SIZE(o.orderLines) as orderLineCount
            FROM Order o 
            WHERE o.status = :status AND o.deleted = false 
            ORDER BY o.orderDate DESC
            """)
    Page<OrderProjections.OrderSummaryProjection> findOrderSummariesByStatus(
            @Param("status") OrderStatus status, Pageable pageable);

    /**
     * Search orders with projection for performance
     */
    @Query("""
            SELECT o.orderId as orderId, o.customerId as customerId, 
                   o.status as status, o.orderDate as orderDate, 
                   o.totalAmount as totalAmount, SIZE(o.orderLines) as orderLineCount
            FROM Order o 
            WHERE (LOWER(o.notes) LIKE LOWER(CONCAT('%', :searchTerm, '%')) 
                   OR CAST(o.orderId AS string) LIKE CONCAT('%', :searchTerm, '%'))
            AND o.deleted = false 
            ORDER BY o.orderDate DESC
            """)
    Page<OrderProjections.OrderSummaryProjection> searchOrderSummaries(
            @Param("searchTerm") String searchTerm, Pageable pageable);
}
