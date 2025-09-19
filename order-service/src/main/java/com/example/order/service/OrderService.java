package com.example.order.service;

import com.example.order.dto.request.*;
import com.example.order.dto.response.*;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Contract for Order management operations.
 * Defines the business interface for order lifecycle management,
 * inventory validation, and audit trail operations.
 */
public interface OrderService {

    /**
     * Creates a new order with full business validation and inventory management.
     * This method handles the complete order creation workflow including:
     * - Input validation
     * - Inventory availability checks
     * - Stock reservation
     * - Order persistence
     * - Outbox event creation
     *
     * @param request The order creation request
     * @return The created order response
     */
    OrderResponse createOrder(CreateOrderRequest request);

    /**
     * Updates an existing order with business rule validation.
     * Only allows updates to orders in modifiable states.
     *
     * @param orderId The ID of the order to update
     * @param request The update request
     * @return The updated order response
     */
    OrderResponse updateOrder(UUID orderId, UpdateOrderRequest request);

    /**
     * Soft deletes an order by marking it as deleted.
     *
     * @param orderId The ID of the order to delete
     */
    void softDeleteOrder(UUID orderId);

    /**
     * Lists orders with filtering and pagination using JPA Specifications.
     *
     * @param filterRequest The filter criteria
     * @return Paginated list of order summaries
     */
    PageResponse<OrderSummaryResponse> listOrders(OrderFilterRequest filterRequest);

    /**
     * Updates order status with lifecycle validation and audit trail.
     *
     * @param orderId The ID of the order
     * @param request The status update request
     * @return The updated order response
     */
    OrderResponse patchStatus(UUID orderId, UpdateOrderStatusRequest request);

    /**
     * Retrieves a single order by ID.
     *
     * @param orderId The order ID
     * @return The order response
     */
    OrderResponse getOrderById(UUID orderId);

    /**
     * Retrieves order history/audit trail.
     *
     * @param orderId The order ID
     * @param pageable Pagination parameters
     * @return Paginated list of order events
     */
    PageResponse<OrderEventResponse> getOrderHistory(UUID orderId, Pageable pageable);
}
