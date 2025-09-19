package com.example.order.repository;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderStatus;
import com.example.order.repository.custom.OrderRepositoryCustom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for Order entity with comprehensive query methods
 * supporting filtering, pagination, and business-specific operations.
 * Extends custom repository for complex queries and specifications for dynamic filtering.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, UUID>,
                                        JpaSpecificationExecutor<Order>,
                                        OrderRepositoryCustom {

    /**
     * Find order by ID with pessimistic lock for concurrent updates
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderId = :orderId AND o.deleted = false")
    Optional<Order> findByIdWithLock(@Param("orderId") UUID orderId);

    /**
     * Find order by ID excluding soft-deleted records
     */
    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderLines WHERE o.orderId = :orderId AND o.deleted = false")
    Optional<Order> findByIdWithOrderLines(@Param("orderId") UUID orderId);

    /**
     * Find all orders for a specific customer with pagination
     */
    @Query("SELECT o FROM Order o WHERE o.customerId = :customerId AND o.deleted = false ORDER BY o.orderDate DESC")
    Page<Order> findByCustomerIdAndNotDeleted(@Param("customerId") UUID customerId, Pageable pageable);

    /**
     * Find orders by status with pagination
     */
    Page<Order> findByStatusAndDeletedFalseOrderByOrderDateDesc(OrderStatus status, Pageable pageable);

    /**
     * Find orders by multiple statuses
     */
    @Query("SELECT o FROM Order o WHERE o.status IN :statuses AND o.deleted = false ORDER BY o.orderDate DESC")
    List<Order> findByStatusIn(@Param("statuses") List<OrderStatus> statuses);

    /**
     * Find orders within date range
     */
    @Query("SELECT o FROM Order o WHERE o.orderDate BETWEEN :startDate AND :endDate AND o.deleted = false ORDER BY o.orderDate DESC")
    Page<Order> findByOrderDateBetweenAndNotDeleted(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    /**
     * Find orders by customer and status
     */
    @Query("SELECT o FROM Order o WHERE o.customerId = :customerId AND o.status = :status AND o.deleted = false ORDER BY o.orderDate DESC")
    Page<Order> findByCustomerIdAndStatusAndNotDeleted(
            @Param("customerId") UUID customerId,
            @Param("status") OrderStatus status,
            Pageable pageable);

    /**
     * Find orders with total amount greater than specified value
     */
    @Query("SELECT o FROM Order o WHERE o.totalAmount >= :minAmount AND o.deleted = false ORDER BY o.totalAmount DESC")
    Page<Order> findByTotalAmountGreaterThanEqualAndNotDeleted(
            @Param("minAmount") BigDecimal minAmount,
            Pageable pageable);

    /**
     * Count orders by status
     */
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status AND o.deleted = false")
    Long countByStatusAndNotDeleted(@Param("status") OrderStatus status);

    /**
     * Count orders by customer
     */
    @Query("SELECT COUNT(o) FROM Order o WHERE o.customerId = :customerId AND o.deleted = false")
    Long countByCustomerIdAndNotDeleted(@Param("customerId") UUID customerId);

    /**
     * Find orders that need status progression (for automated processing)
     */
    @Query("""
            SELECT o FROM Order o 
            WHERE o.status IN ('UNPROCESSED', 'PROCESSING', 'PROCESSED') 
            AND o.deleted = false 
            AND o.lastModified < :beforeDate 
            ORDER BY o.orderDate ASC
            """)
    List<Order> findOrdersForStatusProgression(@Param("beforeDate") LocalDateTime beforeDate);

    /**
     * Calculate total revenue by date range
     */
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o 
            WHERE o.orderDate BETWEEN :startDate AND :endDate 
            AND o.status IN ('PROCESSED', 'SHIPPED') 
            AND o.deleted = false
            """)
    BigDecimal calculateTotalRevenue(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Find orders by customer with total amount filter
     */
    @Query("""
            SELECT o FROM Order o 
            WHERE o.customerId = :customerId 
            AND o.totalAmount BETWEEN :minAmount AND :maxAmount 
            AND o.deleted = false 
            ORDER BY o.orderDate DESC
            """)
    Page<Order> findByCustomerIdAndTotalAmountBetweenAndNotDeleted(
            @Param("customerId") UUID customerId,
            @Param("minAmount") BigDecimal minAmount,
            @Param("maxAmount") BigDecimal maxAmount,
            Pageable pageable);

    /**
     * Find recent orders (last N days) for dashboard
     */
    @Query("""
            SELECT o FROM Order o 
            WHERE o.orderDate >= :sinceDate 
            AND o.deleted = false 
            ORDER BY o.orderDate DESC
            """)
    List<Order> findRecentOrders(@Param("sinceDate") LocalDateTime sinceDate);

    /**
     * Check if customer has any orders
     */
    boolean existsByCustomerIdAndDeletedFalse(UUID customerId);
}
