package com.example.order.repository.custom;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Custom repository interface for complex Order queries that cannot be
 * expressed with standard Spring Data JPA method names.
 */
public interface OrderRepositoryCustom {

    /**
     * Find orders with complex filtering criteria
     */
    Page<Order> findOrdersWithFilters(
            UUID customerId,
            List<OrderStatus> statuses,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String searchTerm,
            Pageable pageable);

    /**
     * Find orders with advanced search capabilities
     */
    Page<Order> searchOrders(String searchQuery, Pageable pageable);

    /**
     * Get order statistics for analytics
     */
    OrderStatistics getOrderStatistics(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Find orders with related data efficiently loaded
     */
    List<Order> findOrdersWithCompleteData(List<UUID> orderIds);

    /**
     * Data transfer object for order statistics
     */
    record OrderStatistics(
            Long totalOrders,
            BigDecimal totalRevenue,
            BigDecimal averageOrderValue,
            Long completedOrders,
            Long pendingOrders,
            Long cancelledOrders
    ) {}
}
