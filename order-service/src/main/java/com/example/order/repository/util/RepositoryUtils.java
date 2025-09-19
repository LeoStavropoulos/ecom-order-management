package com.example.order.repository.util;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderStatus;
import com.example.order.repository.specification.OrderSpecifications;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Utility class providing common repository operations and query builders
 * for consistent data access patterns across the application.
 */
public final class RepositoryUtils {

    private RepositoryUtils() {
        // Utility class
    }

    /**
     * Creates a pageable for order queries with default sorting
     */
    public static Pageable createOrderPageable(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderDate"));
    }

    /**
     * Creates a pageable for order queries with custom sorting
     */
    public static Pageable createOrderPageable(int page, int size, String sortBy, Sort.Direction direction) {
        return PageRequest.of(page, size, Sort.by(direction, sortBy));
    }

    /**
     * Builds a specification for order filtering with common criteria
     */
    public static Specification<Order> buildOrderFilterSpec(
            UUID customerId,
            OrderStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minAmount,
            String searchTerm) {

        return OrderSpecifications.notDeleted()
            .and(OrderSpecifications.hasCustomerId(customerId))
            .and(OrderSpecifications.hasStatus(status))
            .and(OrderSpecifications.createdBetween(startDate, endDate))
            .and(OrderSpecifications.hasTotalAmountGreaterThanOrEqual(minAmount))
            .and(OrderSpecifications.hasNotesContaining(searchTerm));
    }

    /**
     * Builds a specification for dashboard queries (recent orders)
     */
    public static Specification<Order> buildDashboardOrderSpec(int lastDays) {
        LocalDateTime sinceDate = LocalDateTime.now().minusDays(lastDays);
        return OrderSpecifications.notDeleted()
            .and(OrderSpecifications.modifiedAfter(sinceDate));
    }

    /**
     * Builds a specification for high-value customer orders
     */
    public static Specification<Order> buildHighValueCustomerOrderSpec(UUID customerId, BigDecimal threshold) {
        return OrderSpecifications.notDeleted()
            .and(OrderSpecifications.hasCustomerId(customerId))
            .and(OrderSpecifications.isHighValue(threshold))
            .and(OrderSpecifications.isCompleted());
    }

    /**
     * Creates a pageable for inventory queries with default sorting
     */
    public static Pageable createInventoryPageable(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "productName"));
    }

    /**
     * Creates a pageable for audit/event queries with default sorting
     */
    public static Pageable createEventPageable(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "eventDate"));
    }

    /**
     * Standard page sizes for different query types
     */
    public static final class PageSizes {
        public static final int SMALL = 10;
        public static final int MEDIUM = 25;
        public static final int LARGE = 50;
        public static final int DASHBOARD = 20;
        public static final int EXPORT = 1000;

        private PageSizes() {}
    }

    /**
     * Common date ranges for queries
     */
    public static final class DateRanges {
        public static final int LAST_7_DAYS = 7;
        public static final int LAST_30_DAYS = 30;
        public static final int LAST_90_DAYS = 90;
        public static final int LAST_YEAR = 365;

        private DateRanges() {}

        public static LocalDateTime getStartDate(int days) {
            return LocalDateTime.now().minusDays(days);
        }
    }
}
