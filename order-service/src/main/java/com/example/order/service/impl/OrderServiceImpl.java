package com.example.order.service.impl;

import com.example.order.domain.entity.*;
import com.example.order.dto.request.*;
import com.example.order.dto.response.*;
import com.example.order.mapper.*;
import com.example.order.repository.*;
import com.example.order.repository.specification.OrderSpecifications;
import com.example.order.domain.exception.*;
import com.example.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of OrderService for Order management with comprehensive business logic,
 * inventory validation, and outbox pattern implementation.
 *
 * Transaction Management:
 * - All write operations are wrapped in transactions
 * - Outbox events are inserted within the same transaction as business operations
 * - Read operations use read-only transactions for performance
 * - Proper isolation levels to prevent concurrent issues
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderEventRepository orderEventRepository;

    private final OrderMapper orderMapper;
    private final OrderLineMapper orderLineMapper;
    private final PageMapper pageMapper;

    /**
     * Creates a new order with full transactional consistency.
     * All operations (inventory reservation, order creation, outbox event)
     * happen within a single transaction to ensure data consistency.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order for customer: {}", request.customerId());

        try {
            // 1. Validate and reserve inventory for all order lines
            // This must happen first to ensure stock availability
            validateAndReserveInventory(request.orderLines());

            // 2. Create and persist order entity
            Order order = createOrderEntity(request);
            Order savedOrder = orderRepository.save(order);

            // 3. Create outbox event for order creation within same transaction
            // This ensures eventual consistency - if order creation fails, event won't be created
            createOrderCreatedEvent(savedOrder);

            log.info("Successfully created order with ID: {} within transaction", savedOrder.getOrderId());
            return orderMapper.toResponse(savedOrder);

        } catch (Exception e) {
            log.error("Failed to create order for customer: {} - transaction will be rolled back", request.customerId(), e);
            throw e; // This will trigger transaction rollback
        }
    }

    /**
     * Updates an existing order with transactional consistency.
     * Order modifications and audit events are persisted atomically.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public OrderResponse updateOrder(UUID orderId, UpdateOrderRequest request) {
        log.info("Updating order: {} within transaction", orderId);

        Order order = findOrderByIdWithLock(orderId);

        // Validate order can be modified
        if (!order.isModifiable()) {
            throw new InvalidOrderOperationException(
                "Order cannot be modified in current status: " + order.getStatus(), orderId);
        }

        // Update order fields
        orderMapper.updateEntityFromRequest(request, order);

        // Handle order lines updates if provided
        if (request.orderLines() != null && !request.orderLines().isEmpty()) {
            updateOrderLines(order, request.orderLines());
        }

        // Recalculate total amount
        order.calculateTotalAmount();

        // Save order and create audit event within same transaction
        Order savedOrder = orderRepository.save(order);
        createOrderUpdatedEvent(savedOrder);

        log.info("Successfully updated order: {} within transaction", orderId);
        return orderMapper.toResponse(savedOrder);
    }

    /**
     * Soft deletes an order with full transactional consistency.
     * Inventory cleanup and audit events happen atomically.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public void softDeleteOrder(UUID orderId) {
        log.info("Soft deleting order: {} within transaction", orderId);

        Order order = findOrderByIdWithLock(orderId);

        // Validate order can be deleted
        if (order.getStatus() == OrderStatus.SHIPPED) {
            throw new InvalidOrderOperationException(
                "Cannot delete shipped order", orderId);
        }

        // Release reserved inventory for unprocessed/processing orders
        if (order.isModifiable()) {
            releaseOrderInventory(order);
        }

        // Soft delete the order
        order.softDelete();

        // Save order and create audit event within same transaction
        orderRepository.save(order);
        createOrderDeletedEvent(order);

        log.info("Successfully soft deleted order: {} within transaction", orderId);
    }

    /**
     * Lists orders - read-only operation with optimized transaction.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> listOrders(OrderFilterRequest filterRequest) {
        log.debug("Listing orders with filters: customer={}, statuses={}",
                 filterRequest.customerId(), filterRequest.statuses());

        // Build specification from filter request
        Specification<Order> spec = buildOrderSpecification(filterRequest);

        // Create pageable with sorting
        Pageable pageable = createPageable(filterRequest);

        // Execute query
        Page<Order> orderPage = orderRepository.findAll(spec, pageable);

        // Convert to response DTOs
        List<OrderSummaryResponse> content = orderMapper.toSummaryResponseList(orderPage.getContent());

        return pageMapper.toPageResponse(orderPage, orders -> content);
    }

    /**
     * Updates order status with full transactional consistency.
     * Status changes, inventory operations, and outbox events are atomic.
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED,
        rollbackFor = Exception.class
    )
    public OrderResponse patchStatus(UUID orderId, UpdateOrderStatusRequest request) {
        log.info("Updating status for order {} to {} within transaction", orderId, request.status());

        Order order = findOrderByIdWithLock(orderId);
        OrderStatus currentStatus = order.getStatus();
        OrderStatus newStatus = OrderStatus.valueOf(request.status().toUpperCase());

        // Validate status transition
        if (!currentStatus.canTransitionTo(newStatus)) {
            throw new InvalidOrderStatusTransitionException(
                String.format("Invalid status transition from %s to %s", currentStatus, newStatus),
                orderId);
        }

        // Update status
        order.updateStatus(newStatus);

        // Handle business logic for specific status changes
        handleStatusChangeBusinessLogic(order, currentStatus, newStatus);

        // Save order and create events within same transaction
        Order savedOrder = orderRepository.save(order);
        createOrderStatusChangedEvent(savedOrder, currentStatus.toString(), request.reason());

        log.info("Successfully updated order {} status from {} to {} within transaction",
                orderId, currentStatus, newStatus);

        return orderMapper.toResponse(savedOrder);
    }

    /**
     * Retrieves a single order - read-only operation.
     */
    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId) {
        log.debug("Retrieving order: {}", orderId);

        Order order = orderRepository.findByIdWithOrderLines(orderId)
            .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        return orderMapper.toResponse(order);
    }

    /**
     * Retrieves order history - read-only operation.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderEventResponse> getOrderHistory(UUID orderId, Pageable pageable) {
        log.debug("Retrieving order history for: {}", orderId);

        // Verify order exists
        if (!orderRepository.existsById(orderId)) {
            throw new OrderNotFoundException("Order not found: " + orderId);
        }

        Page<OrderEvent> eventPage = orderEventRepository.findByOrderId(orderId, pageable);

        return pageMapper.toPageResponse(eventPage, events ->
            events.stream()
                .map(this::convertToEventResponse)
                .toList());
    }

    // Private helper methods

    /**
     * Validates and reserves inventory with pessimistic locking.
     * This method is called within an existing transaction.
     */
    private void validateAndReserveInventory(List<CreateOrderLineRequest> orderLines) {
        for (CreateOrderLineRequest lineRequest : orderLines) {
            // Use pessimistic lock to prevent concurrent stock issues
            Inventory inventory = inventoryRepository.findByProductIdWithLock(lineRequest.productId())
                .orElseThrow(() -> new InsufficientInventoryException(
                    lineRequest.productId(), lineRequest.quantity(), 0));

            if (!inventory.isAvailable(lineRequest.quantity())) {
                throw new InsufficientInventoryException(
                    lineRequest.productId(),
                    lineRequest.quantity(),
                    inventory.getAvailableQuantity());
            }

            // Reserve the stock within the same transaction
            inventory.reserveStock(lineRequest.quantity());
            inventoryRepository.save(inventory);

            log.debug("Reserved {} units of product {} within transaction",
                     lineRequest.quantity(), lineRequest.productId());
        }
    }

    private Order createOrderEntity(CreateOrderRequest request) {
        Order order = orderMapper.toEntity(request);

        // Create order lines
        List<OrderLine> orderLines = request.orderLines().stream()
            .map(lineRequest -> {
                OrderLine orderLine = orderLineMapper.toEntity(lineRequest);
                orderLine.setOrder(order);
                return orderLine;
            })
            .toList();

        order.getOrderLines().addAll(orderLines);
        order.calculateTotalAmount();

        return order;
    }

    private void updateOrderLines(Order order, List<UpdateOrderLineRequest> lineRequests) {
        // Clear existing order lines
        order.getOrderLines().clear();

        // Add updated order lines
        for (UpdateOrderLineRequest lineRequest : lineRequests) {
            OrderLine orderLine = orderLineMapper.toEntity(lineRequest);
            orderLine.setOrder(order);
            order.addOrderLine(orderLine);
        }
    }

    private void releaseOrderInventory(Order order) {
        for (OrderLine orderLine : order.getOrderLines()) {
            inventoryRepository.findByProductIdWithLock(orderLine.getProductId())
                .ifPresent(inventory -> {
                    inventory.releaseReservedStock(orderLine.getQuantity());
                    inventoryRepository.save(inventory);
                    log.debug("Released {} units of product {}",
                             orderLine.getQuantity(), orderLine.getProductId());
                });
        }
    }

    private void handleStatusChangeBusinessLogic(Order order, OrderStatus oldStatus, OrderStatus newStatus) {
        switch (newStatus) {
            case PROCESSED -> {
                // Confirm inventory sale (move from reserved to sold)
                for (OrderLine orderLine : order.getOrderLines()) {
                    inventoryRepository.findByProductIdWithLock(orderLine.getProductId())
                        .ifPresent(inventory -> {
                            inventory.confirmSale(orderLine.getQuantity());
                            inventoryRepository.save(inventory);
                        });
                }
            }
            case CANCELLED -> {
                // Release reserved inventory
                if (oldStatus == OrderStatus.UNPROCESSED || oldStatus == OrderStatus.PROCESSING) {
                    releaseOrderInventory(order);
                }
            }
        }
    }

    private Order findOrderByIdWithLock(UUID orderId) {
        return orderRepository.findByIdWithLock(orderId)
            .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
    }

    private Specification<Order> buildOrderSpecification(OrderFilterRequest filter) {
        List<OrderStatus> statuses = filter.statuses() != null ?
            filter.statuses().stream().map(s -> OrderStatus.valueOf(s.toUpperCase())).toList() : null;

        return OrderSpecifications.withCriteria(
            filter.customerId(),
            statuses,
            filter.startDate(),
            filter.endDate(),
            filter.minAmount(),
            filter.maxAmount(),
            filter.searchTerm()
        );
    }

    private Pageable createPageable(OrderFilterRequest filter) {
        return org.springframework.data.domain.PageRequest.of(
            filter.page(),
            filter.size(),
            org.springframework.data.domain.Sort.Direction.fromString(filter.sortDirection()),
            filter.sortBy()
        );
    }

    // Event creation methods

    private void createOrderCreatedEvent(Order order) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.ORDER_CREATED);
        event.setDescription("Order created with " + order.getOrderLines().size() + " items");
        event.setEventData(buildOrderCreatedEventData(order));

        orderEventRepository.save(event);
    }

    private void createOrderUpdatedEvent(Order order) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.ORDER_UPDATED);
        event.setDescription("Order was updated");
        event.setEventData(buildOrderEventData(order));

        orderEventRepository.save(event);
    }

    private void createOrderDeletedEvent(Order order) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.ORDER_DELETED);
        event.setDescription("Order was soft deleted");
        event.setEventData(buildOrderEventData(order));

        orderEventRepository.save(event);
    }

    private void createOrderStatusChangedEvent(Order order, String previousStatus, String reason) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.STATUS_CHANGED);
        event.setDescription(String.format("Order status changed from %s to %s. Reason: %s",
                   previousStatus, order.getStatus(), reason != null ? reason : "No reason provided"));
        event.setEventData(buildStatusChangeEventData(previousStatus, order.getStatus().toString(), reason));

        orderEventRepository.save(event);
    }

    private String buildOrderCreatedEventData(Order order) {
        return String.format("""
            {
                "orderId": "%s",
                "customerId": "%s",
                "totalAmount": %s,
                "orderLinesCount": %d,
                "timestamp": "%s"
            }
            """,
            order.getOrderId(),
            order.getCustomerId(),
            order.getTotalAmount(),
            order.getOrderLines().size(),
            LocalDateTime.now()
        );
    }

    private String buildOrderEventData(Order order) {
        return String.format("""
            {
                "orderId": "%s",
                "customerId": "%s",
                "status": "%s",
                "totalAmount": %s,
                "timestamp": "%s"
            }
            """,
            order.getOrderId(),
            order.getCustomerId(),
            order.getStatus(),
            order.getTotalAmount(),
            LocalDateTime.now()
        );
    }

    private String buildStatusChangeEventData(String previousStatus, String newStatus, String reason) {
        return String.format("""
            {
                "previousStatus": "%s",
                "newStatus": "%s",
                "reason": "%s",
                "timestamp": "%s"
            }
            """,
            previousStatus,
            newStatus,
            reason != null ? reason : "",
            LocalDateTime.now()
        );
    }

    private OrderEventResponse convertToEventResponse(OrderEvent event) {
        return new OrderEventResponse(
            event.getEventId(),
            event.getOrder().getOrderId(),
            event.getEventType().toString(),
            event.getEventDate(),
            event.getDescription(),
            event.getUserId(),
            event.getUserName(),
            event.getProcessed(),
            event.getProcessedDate()
        );
    }
}
