package com.example.order.repository.custom.impl;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderStatus;
import com.example.order.repository.custom.OrderRepositoryCustom;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of custom repository methods using JPA Criteria API
 * for complex queries that require dynamic filtering and joins.
 */
@Repository
public class OrderRepositoryCustomImpl implements OrderRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<Order> findOrdersWithFilters(
            UUID customerId,
            List<OrderStatus> statuses,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String searchTerm,
            Pageable pageable) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Order> query = cb.createQuery(Order.class);
        Root<Order> root = query.from(Order.class);

        List<Predicate> predicates = new ArrayList<>();

        // Base predicate - not deleted
        predicates.add(cb.equal(root.get("deleted"), false));

        // Customer filter
        if (customerId != null) {
            predicates.add(cb.equal(root.get("customerId"), customerId));
        }

        // Status filter
        if (statuses != null && !statuses.isEmpty()) {
            predicates.add(root.get("status").in(statuses));
        }

        // Date range filter
        if (startDate != null && endDate != null) {
            predicates.add(cb.between(root.get("orderDate"), startDate, endDate));
        } else if (startDate != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("orderDate"), startDate));
        } else if (endDate != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("orderDate"), endDate));
        }

        // Amount range filter
        if (minAmount != null && maxAmount != null) {
            predicates.add(cb.between(root.get("totalAmount"), minAmount, maxAmount));
        } else if (minAmount != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("totalAmount"), minAmount));
        } else if (maxAmount != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("totalAmount"), maxAmount));
        }

        // Search term filter (searches in notes)
        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            String searchPattern = "%" + searchTerm.toLowerCase() + "%";
            predicates.add(cb.like(cb.lower(root.get("notes")), searchPattern));
        }

        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(cb.desc(root.get("orderDate")));

        // Execute count query for pagination
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Order> countRoot = countQuery.from(Order.class);
        countQuery.select(cb.count(countRoot));
        countQuery.where(predicates.toArray(new Predicate[0]));
        Long totalElements = entityManager.createQuery(countQuery).getSingleResult();

        // Execute main query with pagination
        TypedQuery<Order> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Order> orders = typedQuery.getResultList();

        return new PageImpl<>(orders, pageable, totalElements);
    }

    @Override
    public Page<Order> searchOrders(String searchQuery, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Order> query = cb.createQuery(Order.class);
        Root<Order> root = query.from(Order.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(root.get("deleted"), false));

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String searchPattern = "%" + searchQuery.toLowerCase() + "%";

            List<Predicate> searchPredicates = new ArrayList<>();
            searchPredicates.add(cb.like(cb.lower(root.get("notes")), searchPattern));
            searchPredicates.add(cb.like(cb.lower(cb.toString(root.get("orderId"))), searchPattern));
            searchPredicates.add(cb.like(cb.lower(cb.toString(root.get("customerId"))), searchPattern));

            predicates.add(cb.or(searchPredicates.toArray(new Predicate[0])));
        }

        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(cb.desc(root.get("orderDate")));

        // Count query
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Order> countRoot = countQuery.from(Order.class);
        countQuery.select(cb.count(countRoot));
        countQuery.where(predicates.toArray(new Predicate[0]));
        Long totalElements = entityManager.createQuery(countQuery).getSingleResult();

        // Execute with pagination
        TypedQuery<Order> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<Order> orders = typedQuery.getResultList();

        return new PageImpl<>(orders, pageable, totalElements);
    }

    @Override
    public OrderStatistics getOrderStatistics(LocalDateTime startDate, LocalDateTime endDate) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        // Main statistics query
        CriteriaQuery<Object[]> query = cb.createQuery(Object[].class);
        Root<Order> root = query.from(Order.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(root.get("deleted"), false));

        if (startDate != null && endDate != null) {
            predicates.add(cb.between(root.get("orderDate"), startDate, endDate));
        }

        query.multiselect(
            cb.count(root),
            cb.sum(root.get("totalAmount")),
            cb.avg(root.get("totalAmount")),
            cb.count(cb.selectCase()
                .when(cb.or(
                    cb.equal(root.get("status"), OrderStatus.PROCESSED),
                    cb.equal(root.get("status"), OrderStatus.SHIPPED)
                ), 1)
                .otherwise((Integer) null)),
            cb.count(cb.selectCase()
                .when(cb.or(
                    cb.equal(root.get("status"), OrderStatus.UNPROCESSED),
                    cb.equal(root.get("status"), OrderStatus.PROCESSING)
                ), 1)
                .otherwise((Integer) null)),
            cb.count(cb.selectCase()
                .when(cb.equal(root.get("status"), OrderStatus.CANCELLED), 1)
                .otherwise((Integer) null))
        );

        query.where(predicates.toArray(new Predicate[0]));

        Object[] result = entityManager.createQuery(query).getSingleResult();

        return new OrderStatistics(
            (Long) result[0],
            (BigDecimal) result[1] != null ? (BigDecimal) result[1] : BigDecimal.ZERO,
            (Double) result[2] != null ? BigDecimal.valueOf((Double) result[2]) : BigDecimal.ZERO,
            (Long) result[3],
            (Long) result[4],
            (Long) result[5]
        );
    }

    @Override
    public List<Order> findOrdersWithCompleteData(List<UUID> orderIds) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Order> query = cb.createQuery(Order.class);
        Root<Order> root = query.from(Order.class);

        // Fetch join for performance
        root.fetch("orderLines", JoinType.LEFT);
        root.fetch("events", JoinType.LEFT);

        query.where(
            cb.and(
                root.get("orderId").in(orderIds),
                cb.equal(root.get("deleted"), false)
            )
        );

        query.distinct(true);
        query.orderBy(cb.desc(root.get("orderDate")));

        return entityManager.createQuery(query).getResultList();
    }
}
