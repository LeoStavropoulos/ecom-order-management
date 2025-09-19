package com.example.order.repository.specification;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA Specifications for Order entity providing reusable query predicates
 * that can be combined for dynamic filtering scenarios.
 */
public class OrderSpecifications {

    /**
     * Base specification for non-deleted orders
     */
    public static Specification<Order> notDeleted() {
        return (root, query, cb) -> cb.equal(root.get("deleted"), false);
    }

    /**
     * Specification for orders by customer ID
     */
    public static Specification<Order> hasCustomerId(UUID customerId) {
        return (root, query, cb) -> customerId == null ?
            cb.conjunction() : cb.equal(root.get("customerId"), customerId);
    }

    /**
     * Specification for orders with specific status
     */
    public static Specification<Order> hasStatus(OrderStatus status) {
        return (root, query, cb) -> status == null ?
            cb.conjunction() : cb.equal(root.get("status"), status);
    }

    /**
     * Specification for orders with status in list
     */
    public static Specification<Order> hasStatusIn(List<OrderStatus> statuses) {
        return (root, query, cb) -> (statuses == null || statuses.isEmpty()) ?
            cb.conjunction() : root.get("status").in(statuses);
    }

    /**
     * Specification for orders within date range
     */
    public static Specification<Order> createdBetween(LocalDateTime startDate, LocalDateTime endDate) {
        return (root, query, cb) -> {
            if (startDate == null && endDate == null) {
                return cb.conjunction();
            }
            if (startDate != null && endDate != null) {
                return cb.between(root.get("orderDate"), startDate, endDate);
            }
            if (startDate != null) {
                return cb.greaterThanOrEqualTo(root.get("orderDate"), startDate);
            }
            return cb.lessThanOrEqualTo(root.get("orderDate"), endDate);
        };
    }

    /**
     * Specification for orders with total amount greater than or equal to minimum
     */
    public static Specification<Order> hasTotalAmountGreaterThanOrEqual(BigDecimal minAmount) {
        return (root, query, cb) -> minAmount == null ?
            cb.conjunction() : cb.greaterThanOrEqualTo(root.get("totalAmount"), minAmount);
    }

    /**
     * Specification for orders with total amount less than or equal to maximum
     */
    public static Specification<Order> hasTotalAmountLessThanOrEqual(BigDecimal maxAmount) {
        return (root, query, cb) -> maxAmount == null ?
            cb.conjunction() : cb.lessThanOrEqualTo(root.get("totalAmount"), maxAmount);
    }

    /**
     * Specification for orders with total amount within range
     */
    public static Specification<Order> hasTotalAmountBetween(BigDecimal minAmount, BigDecimal maxAmount) {
        return (root, query, cb) -> {
            if (minAmount == null && maxAmount == null) {
                return cb.conjunction();
            }
            if (minAmount != null && maxAmount != null) {
                return cb.between(root.get("totalAmount"), minAmount, maxAmount);
            }
            if (minAmount != null) {
                return cb.greaterThanOrEqualTo(root.get("totalAmount"), minAmount);
            }
            return cb.lessThanOrEqualTo(root.get("totalAmount"), maxAmount);
        };
    }

    /**
     * Specification for text search in order notes
     */
    public static Specification<Order> hasNotesContaining(String searchTerm) {
        return (root, query, cb) -> {
            if (searchTerm == null || searchTerm.trim().isEmpty()) {
                return cb.conjunction();
            }
            String pattern = "%" + searchTerm.toLowerCase() + "%";
            return cb.like(cb.lower(root.get("notes")), pattern);
        };
    }

    /**
     * Specification for orders modified after specific date
     */
    public static Specification<Order> modifiedAfter(LocalDateTime date) {
        return (root, query, cb) -> date == null ?
            cb.conjunction() : cb.greaterThan(root.get("lastModified"), date);
    }

    /**
     * Specification for orders that can be modified (business rule)
     */
    public static Specification<Order> isModifiable() {
        return (root, query, cb) -> cb.or(
            cb.equal(root.get("status"), OrderStatus.UNPROCESSED),
            cb.equal(root.get("status"), OrderStatus.PROCESSING)
        );
    }

    /**
     * Specification for completed orders (processed or shipped)
     */
    public static Specification<Order> isCompleted() {
        return (root, query, cb) -> cb.or(
            cb.equal(root.get("status"), OrderStatus.PROCESSED),
            cb.equal(root.get("status"), OrderStatus.SHIPPED)
        );
    }

    /**
     * Specification for pending orders (unprocessed or processing)
     */
    public static Specification<Order> isPending() {
        return (root, query, cb) -> cb.or(
            cb.equal(root.get("status"), OrderStatus.UNPROCESSED),
            cb.equal(root.get("status"), OrderStatus.PROCESSING)
        );
    }

    /**
     * Specification for high-value orders above threshold
     */
    public static Specification<Order> isHighValue(BigDecimal threshold) {
        return (root, query, cb) -> threshold == null ?
            cb.conjunction() : cb.greaterThan(root.get("totalAmount"), threshold);
    }

    /**
     * Complex specification builder for multiple criteria
     */
    public static Specification<Order> withCriteria(
            UUID customerId,
            List<OrderStatus> statuses,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String searchTerm) {

        return notDeleted()
            .and(hasCustomerId(customerId))
            .and(hasStatusIn(statuses))
            .and(createdBetween(startDate, endDate))
            .and(hasTotalAmountBetween(minAmount, maxAmount))
            .and(hasNotesContaining(searchTerm));
    }

    /**
     * Specification for orders with order lines containing specific product
     */
    public static Specification<Order> hasProductInOrderLines(UUID productId) {
        return (root, query, cb) -> {
            if (productId == null) {
                return cb.conjunction();
            }
            var orderLinesJoin = root.join("orderLines");
            return cb.equal(orderLinesJoin.get("productId"), productId);
        };
    }

    /**
     * Specification for orders with specific number of order lines
     */
    public static Specification<Order> hasOrderLineCount(Integer minCount, Integer maxCount) {
        return (root, query, cb) -> {
            var orderLinesJoin = root.join("orderLines");
            query.groupBy(root.get("orderId"));

            List<Predicate> predicates = new ArrayList<>();
            if (minCount != null) {
                predicates.add(cb.greaterThanOrEqualTo(cb.count(orderLinesJoin), minCount.longValue()));
            }
            if (maxCount != null) {
                predicates.add(cb.lessThanOrEqualTo(cb.count(orderLinesJoin), maxCount.longValue()));
            }

            return predicates.isEmpty() ? cb.conjunction() :
                cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
