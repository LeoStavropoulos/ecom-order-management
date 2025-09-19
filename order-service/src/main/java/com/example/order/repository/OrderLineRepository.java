package com.example.order.repository;

import com.example.order.domain.entity.OrderLine;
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
 * Repository interface for OrderLine entity supporting product-based queries
 * and order line analytics for business intelligence.
 */
@Repository
public interface OrderLineRepository extends JpaRepository<OrderLine, UUID> {

    /**
     * Find all order lines for a specific order
     */
    @Query("SELECT ol FROM OrderLine ol WHERE ol.order.orderId = :orderId ORDER BY ol.createdDate ASC")
    List<OrderLine> findByOrderId(@Param("orderId") UUID orderId);

    /**
     * Find order lines by product ID across all orders
     */
    @Query("SELECT ol FROM OrderLine ol WHERE ol.productId = :productId ORDER BY ol.createdDate DESC")
    Page<OrderLine> findByProductId(@Param("productId") UUID productId, Pageable pageable);

    /**
     * Find order lines by product ID for a specific customer
     */
    @Query("""
            SELECT ol FROM OrderLine ol 
            WHERE ol.productId = :productId 
            AND ol.order.customerId = :customerId 
            AND ol.order.deleted = false
            ORDER BY ol.createdDate DESC
            """)
    List<OrderLine> findByProductIdAndCustomerId(
            @Param("productId") UUID productId,
            @Param("customerId") UUID customerId);

    /**
     * Calculate total quantity sold for a product within date range
     */
    @Query("""
            SELECT COALESCE(SUM(ol.quantity), 0) FROM OrderLine ol 
            WHERE ol.productId = :productId 
            AND ol.createdDate BETWEEN :startDate AND :endDate
            AND ol.order.status IN ('PROCESSED', 'SHIPPED')
            AND ol.order.deleted = false
            """)
    Long calculateTotalQuantitySold(
            @Param("productId") UUID productId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Calculate total revenue for a product within date range
     */
    @Query("""
            SELECT COALESCE(SUM(ol.lineTotal), 0) FROM OrderLine ol 
            WHERE ol.productId = :productId 
            AND ol.createdDate BETWEEN :startDate AND :endDate
            AND ol.order.status IN ('PROCESSED', 'SHIPPED')
            AND ol.order.deleted = false
            """)
    BigDecimal calculateProductRevenue(
            @Param("productId") UUID productId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Find top-selling products by quantity
     */
    @Query("""
            SELECT ol.productId, ol.productName, SUM(ol.quantity) as totalQuantity
            FROM OrderLine ol 
            WHERE ol.createdDate BETWEEN :startDate AND :endDate
            AND ol.order.status IN ('PROCESSED', 'SHIPPED')
            AND ol.order.deleted = false
            GROUP BY ol.productId, ol.productName
            ORDER BY totalQuantity DESC
            """)
    List<Object[]> findTopSellingProductsByQuantity(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    /**
     * Find top-selling products by revenue
     */
    @Query("""
            SELECT ol.productId, ol.productName, SUM(ol.lineTotal) as totalRevenue
            FROM OrderLine ol 
            WHERE ol.createdDate BETWEEN :startDate AND :endDate
            AND ol.order.status IN ('PROCESSED', 'SHIPPED')
            AND ol.order.deleted = false
            GROUP BY ol.productId, ol.productName
            ORDER BY totalRevenue DESC
            """)
    List<Object[]> findTopSellingProductsByRevenue(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    /**
     * Find order lines with quantity greater than specified amount
     */
    @Query("""
            SELECT ol FROM OrderLine ol 
            WHERE ol.quantity >= :minQuantity 
            AND ol.order.deleted = false
            ORDER BY ol.quantity DESC
            """)
    Page<OrderLine> findByQuantityGreaterThanEqual(@Param("minQuantity") Integer minQuantity, Pageable pageable);

    /**
     * Find order lines by price range
     */
    @Query("""
            SELECT ol FROM OrderLine ol 
            WHERE ol.unitPrice BETWEEN :minPrice AND :maxPrice 
            AND ol.order.deleted = false
            ORDER BY ol.unitPrice DESC
            """)
    Page<OrderLine> findByUnitPriceBetween(
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable);

    /**
     * Count total order lines for a specific product
     */
    @Query("""
            SELECT COUNT(ol) FROM OrderLine ol 
            WHERE ol.productId = :productId 
            AND ol.order.deleted = false
            """)
    Long countByProductId(@Param("productId") UUID productId);

    /**
     * Find order lines for products that appear in multiple orders (popular products)
     */
    @Query("""
            SELECT ol FROM OrderLine ol 
            WHERE ol.productId IN (
                SELECT ol2.productId FROM OrderLine ol2 
                WHERE ol2.order.deleted = false
                GROUP BY ol2.productId 
                HAVING COUNT(DISTINCT ol2.order.orderId) >= :minOrderCount
            )
            AND ol.order.deleted = false
            ORDER BY ol.createdDate DESC
            """)
    List<OrderLine> findOrderLinesForPopularProducts(@Param("minOrderCount") Long minOrderCount);

    /**
     * Calculate average order line value
     */
    @Query("""
            SELECT AVG(ol.lineTotal) FROM OrderLine ol 
            WHERE ol.createdDate BETWEEN :startDate AND :endDate
            AND ol.order.deleted = false
            """)
    BigDecimal calculateAverageOrderLineValue(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
