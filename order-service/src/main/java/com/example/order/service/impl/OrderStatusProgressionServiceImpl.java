package com.example.order.service.impl;

import com.example.order.config.OrderStatusProgressionProperties;
import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderLine;
import com.example.order.domain.entity.OrderStatus;
import com.example.order.domain.entity.Inventory;
import com.example.order.domain.exception.InvalidOrderOperationException;
import com.example.order.domain.exception.InsufficientInventoryException;
import com.example.order.repository.OrderRepository;
import com.example.order.repository.InventoryRepository;
import com.example.order.service.OrderStatusProgressionService;
import com.example.order.service.OrderService;
import com.example.order.dto.request.UpdateOrderStatusRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Implementation of OrderStatusProgressionService for automatic order status progression.
 * Handles scheduled progression of orders through their lifecycle stages.
 *
 * The service simulates real-world order processing by automatically progressing orders
 * through status changes based on configurable time delays.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(value = "order.status-progression.enabled", havingValue = "true", matchIfMissing = true)
public class OrderStatusProgressionServiceImpl implements OrderStatusProgressionService {

    private final OrderStatusProgressionProperties properties;
    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderService orderService;

    // Statistics counters for monitoring
    private final AtomicLong totalProcessedCounter = new AtomicLong(0);
    private final AtomicLong unprocessedToProcessingCounter = new AtomicLong(0);
    private final AtomicLong processingToProcessedCounter = new AtomicLong(0);
    private final AtomicLong processedToShippedCounter = new AtomicLong(0);
    private final AtomicLong errorsCounter = new AtomicLong(0);

    /**
     * Main scheduled method that processes order status progression.
     * Runs at the configured interval and processes all eligible orders.
     */
    @Override
    @Scheduled(fixedDelayString = "#{@orderStatusProgressionProperties.checkInterval}")
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void processStatusProgression() {
        if (!properties.isEnabled()) {
            log.debug("Order status progression is disabled");
            return;
        }

        log.info("Starting automatic order status progression cycle");

        try {
            // Process each status transition in order
            progressUnprocessedOrders();
            progressProcessingOrders();
            progressProcessedOrders();

            log.info("Completed automatic order status progression cycle");

        } catch (Exception e) {
            log.error("Error during automatic order status progression", e);
            errorsCounter.incrementAndGet();
        }
    }

    /**
     * Progresses orders from UNPROCESSED to PROCESSING status.
     * Includes inventory validation to ensure orders can still be fulfilled.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void progressUnprocessedOrders() {
        LocalDateTime cutoffTime = LocalDateTime.now()
            .minusMinutes(properties.getDelays().getUnprocessedToProcessing());

        LocalDateTime maxAge = LocalDateTime.now()
            .minusHours(properties.getMaxOrderAgeHours());

        List<Order> ordersToProgress = orderRepository.findOrdersForStatusProgression(cutoffTime)
            .stream()
            .filter(order -> order.getStatus() == OrderStatus.UNPROCESSED)
            .filter(order -> order.getOrderDate().isAfter(maxAge))
            .limit(properties.getBatchSize())
            .toList();

        log.debug("Found {} UNPROCESSED orders eligible for progression", ordersToProgress.size());

        for (Order order : ordersToProgress) {
            try {
                // Validate inventory is still available before progressing
                if (validateInventoryForOrder(order)) {
                    progressOrderStatus(order.getOrderId(), OrderStatus.PROCESSING,
                        "Automatically progressed to PROCESSING after validation period");
                    unprocessedToProcessingCounter.incrementAndGet();
                    totalProcessedCounter.incrementAndGet();

                    log.debug("Progressed order {} from UNPROCESSED to PROCESSING", order.getOrderId());
                } else {
                    log.warn("Order {} cannot be progressed due to insufficient inventory", order.getOrderId());
                    // Could optionally cancel order here or send notification
                }
            } catch (Exception e) {
                log.error("Failed to progress order {} from UNPROCESSED to PROCESSING", order.getOrderId(), e);
                errorsCounter.incrementAndGet();
            }
        }
    }

    /**
     * Progresses orders from PROCESSING to PROCESSED status.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void progressProcessingOrders() {
        LocalDateTime cutoffTime = LocalDateTime.now()
            .minusMinutes(properties.getDelays().getProcessingToProcessed());

        LocalDateTime maxAge = LocalDateTime.now()
            .minusHours(properties.getMaxOrderAgeHours());

        List<Order> ordersToProgress = orderRepository.findOrdersForStatusProgression(cutoffTime)
            .stream()
            .filter(order -> order.getStatus() == OrderStatus.PROCESSING)
            .filter(order -> order.getOrderDate().isAfter(maxAge))
            .limit(properties.getBatchSize())
            .toList();

        log.debug("Found {} PROCESSING orders eligible for progression", ordersToProgress.size());

        for (Order order : ordersToProgress) {
            try {
                progressOrderStatus(order.getOrderId(), OrderStatus.PROCESSED,
                    "Automatically progressed to PROCESSED after fulfillment period");
                processingToProcessedCounter.incrementAndGet();
                totalProcessedCounter.incrementAndGet();

                log.debug("Progressed order {} from PROCESSING to PROCESSED", order.getOrderId());
            } catch (Exception e) {
                log.error("Failed to progress order {} from PROCESSING to PROCESSED", order.getOrderId(), e);
                errorsCounter.incrementAndGet();
            }
        }
    }

    /**
     * Progresses orders from PROCESSED to SHIPPED status.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void progressProcessedOrders() {
        LocalDateTime cutoffTime = LocalDateTime.now()
            .minusMinutes(properties.getDelays().getProcessedToShipped());

        LocalDateTime maxAge = LocalDateTime.now()
            .minusHours(properties.getMaxOrderAgeHours());

        List<Order> ordersToProgress = orderRepository.findOrdersForStatusProgression(cutoffTime)
            .stream()
            .filter(order -> order.getStatus() == OrderStatus.PROCESSED)
            .filter(order -> order.getOrderDate().isAfter(maxAge))
            .limit(properties.getBatchSize())
            .toList();

        log.debug("Found {} PROCESSED orders eligible for progression", ordersToProgress.size());

        for (Order order : ordersToProgress) {
            try {
                progressOrderStatus(order.getOrderId(), OrderStatus.SHIPPED,
                    "Automatically progressed to SHIPPED after shipping preparation period");
                processedToShippedCounter.incrementAndGet();
                totalProcessedCounter.incrementAndGet();

                log.info("Order {} has been automatically shipped", order.getOrderId());
            } catch (Exception e) {
                log.error("Failed to progress order {} from PROCESSED to SHIPPED", order.getOrderId(), e);
                errorsCounter.incrementAndGet();
            }
        }
    }

    /**
     * Manually triggers status progression for a specific order.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public boolean progressOrder(UUID orderId) {
        try {
            Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new InvalidOrderOperationException("Order not found", orderId));

            OrderStatus nextStatus = determineNextStatus(order.getStatus());
            if (nextStatus != null) {
                // Validate inventory for UNPROCESSED -> PROCESSING transition
                if (order.getStatus() == OrderStatus.UNPROCESSED && !validateInventoryForOrder(order)) {
                    log.warn("Cannot progress order {} due to insufficient inventory", orderId);
                    return false;
                }

                progressOrderStatus(orderId, nextStatus, "Manually triggered status progression");
                totalProcessedCounter.incrementAndGet();

                log.info("Manually progressed order {} from {} to {}", orderId, order.getStatus(), nextStatus);
                return true;
            } else {
                log.info("Order {} cannot be progressed further from status {}", orderId, order.getStatus());
                return false;
            }
        } catch (Exception e) {
            log.error("Failed to manually progress order {}", orderId, e);
            errorsCounter.incrementAndGet();
            return false;
        }
    }

    /**
     * Gets statistics about automatic status progression.
     */
    @Override
    public StatusProgressionStats getProgressionStats() {
        return new StatusProgressionStats(
            totalProcessedCounter.get(),
            unprocessedToProcessingCounter.get(),
            processingToProcessedCounter.get(),
            processedToShippedCounter.get(),
            errorsCounter.get()
        );
    }

    // Private helper methods

    /**
     * Validates that inventory is still available for all order lines.
     */
    private boolean validateInventoryForOrder(Order order) {
        try {
            for (OrderLine orderLine : order.getOrderLines()) {
                Inventory inventory = inventoryRepository.findByProductId(orderLine.getProductId())
                    .orElse(null);

                if (inventory == null || !inventory.isAvailable(orderLine.getQuantity())) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.warn("Error validating inventory for order {}", order.getOrderId(), e);
            return false;
        }
    }

    /**
     * Determines the next status in the progression sequence.
     */
    private OrderStatus determineNextStatus(OrderStatus currentStatus) {
        return switch (currentStatus) {
            case UNPROCESSED -> OrderStatus.PROCESSING;
            case PROCESSING -> OrderStatus.PROCESSED;
            case PROCESSED -> OrderStatus.SHIPPED;
            case SHIPPED, CANCELLED -> null; // Terminal states
        };
    }

    /**
     * Updates order status using the OrderService to ensure proper business logic.
     */
    private void progressOrderStatus(UUID orderId, OrderStatus newStatus, String reason) {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(newStatus.name(), reason);
        orderService.patchStatus(orderId, request);
    }
}
