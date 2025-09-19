package com.example.order.controller;

import com.example.order.dto.request.*;
import com.example.order.dto.response.*;
import com.example.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller for Order Management API.
 * Handles all order-related HTTP requests with proper validation and status codes.
 * Implements the OpenAPI specification for order management endpoints including:
 * - Order creation and modification
 * - Order retrieval and listing with filters
 * - Order status management
 * - Order audit trail access
 */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Orders", description = "Order management operations")
public class OrderController {

    private final OrderService orderService;

    /**
     * Creates a new order.
     *
     * @param request Order creation request with customer ID and order lines
     * @return Created order with 201 status
     */
    @PostMapping
    @Operation(summary = "Create a new order", description = "Creates a new order with order lines and inventory validation")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Order created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "409", description = "Insufficient inventory"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody @NotNull CreateOrderRequest request) {

        log.info("Creating order for customer: {}", request.customerId());

        try {
            OrderResponse createdOrder = orderService.createOrder(request);
            log.info("Successfully created order: {}", createdOrder.orderId());

            return ResponseEntity.status(HttpStatus.CREATED).body(createdOrder);

        } catch (Exception e) {
            log.error("Failed to create order for customer: {}", request.customerId(), e);
            throw e; // Let global exception handler manage the response
        }
    }

    /**
     * Lists orders with optional filtering and pagination.
     *
     * @param status Optional order status filter
     * @param customerId Optional customer ID filter
     * @param fromDate Optional start date filter
     * @param toDate Optional end date filter
     * @param page Page number (default 0)
     * @param size Page size (default 20)
     * @return Paginated list of order summaries
     */
    @GetMapping
    @Operation(summary = "List orders with filters", description = "Retrieves a paginated list of orders with optional filtering")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Orders retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid filter parameters")
    })
    public ResponseEntity<PageResponse<OrderSummaryResponse>> listOrders(
            @Parameter(description = "Filter by order status")
            @RequestParam(required = false) String status,

            @Parameter(description = "Filter by customer ID")
            @RequestParam(required = false) UUID customerId,

            @Parameter(description = "Filter orders from this date")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,

            @Parameter(description = "Filter orders to this date")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,

            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,

            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "orderDate") String sortBy,

            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "DESC") String sortDirection) {

        log.debug("Listing orders with filters - status: {}, customer: {}, from: {}, to: {}",
                 status, customerId, fromDate, toDate);

        // Build filter request
        OrderFilterRequest filterRequest = new OrderFilterRequest(
            customerId,
            status != null ? List.of(status) : null,
            fromDate != null ? fromDate.atStartOfDay() : null,
            toDate != null ? toDate.atTime(23, 59, 59) : null,
            null, // minAmount
            null, // maxAmount
            null, // searchTerm
            page,
            size,
            sortBy,
            sortDirection
        );

        PageResponse<OrderSummaryResponse> orders = orderService.listOrders(filterRequest);

        return ResponseEntity.ok(orders);
    }

    /**
     * Retrieves a specific order by ID.
     *
     * @param orderId Order ID
     * @return Order details with order lines
     */
    @GetMapping("/{orderId}")
    @Operation(summary = "Get an order by ID", description = "Retrieves complete order details including order lines")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order found"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderResponse> getOrder(
            @Parameter(description = "Order ID", required = true)
            @PathVariable @NotNull UUID orderId) {

        log.debug("Retrieving order: {}", orderId);

        OrderResponse order = orderService.getOrderById(orderId);
        return ResponseEntity.ok(order);
    }

    /**
     * Updates an existing order.
     *
     * @param orderId Order ID to update
     * @param request Update request with modified order data
     * @return Updated order
     */
    @PutMapping("/{orderId}")
    @Operation(summary = "Update an order", description = "Updates an existing order (only allowed for modifiable orders)")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "409", description = "Order cannot be modified in current status")
    })
    public ResponseEntity<OrderResponse> updateOrder(
            @Parameter(description = "Order ID", required = true)
            @PathVariable @NotNull UUID orderId,

            @Valid @RequestBody @NotNull UpdateOrderRequest request) {

        log.info("Updating order: {}", orderId);

        OrderResponse updatedOrder = orderService.updateOrder(orderId, request);

        log.info("Successfully updated order: {}", orderId);
        return ResponseEntity.ok(updatedOrder);
    }

    /**
     * Soft deletes an order.
     *
     * @param orderId Order ID to delete
     * @return No content response
     */
    @DeleteMapping("/{orderId}")
    @Operation(summary = "Soft delete an order", description = "Marks an order as deleted (cannot delete shipped orders)")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Order deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "409", description = "Order cannot be deleted in current status")
    })
    public ResponseEntity<Void> deleteOrder(
            @Parameter(description = "Order ID", required = true)
            @PathVariable @NotNull UUID orderId) {

        log.info("Deleting order: {}", orderId);

        orderService.softDeleteOrder(orderId);

        log.info("Successfully deleted order: {}", orderId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Updates order status.
     *
     * @param orderId Order ID
     * @param request Status update request
     * @return Updated order
     */
    @PatchMapping("/{orderId}/status")
    @Operation(summary = "Update order status", description = "Updates order status with lifecycle validation")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Status updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid status or transition"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "409", description = "Invalid status transition")
    })
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @Parameter(description = "Order ID", required = true)
            @PathVariable @NotNull UUID orderId,

            @Valid @RequestBody @NotNull UpdateOrderStatusRequest request) {

        log.info("Updating status for order {} to {}", orderId, request.status());

        OrderResponse updatedOrder = orderService.patchStatus(orderId, request);

        log.info("Successfully updated order {} status to {}", orderId, request.status());
        return ResponseEntity.ok(updatedOrder);
    }

    /**
     * Retrieves order audit trail/history.
     *
     * @param orderId Order ID
     * @param page Page number (default 0)
     * @param size Page size (default 20)
     * @return Paginated order history
     */
    @GetMapping("/{orderId}/history")
    @Operation(summary = "Get order audit trail", description = "Retrieves the complete audit history for an order")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order history retrieved"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<PageResponse<OrderEventResponse>> getOrderHistory(
            @Parameter(description = "Order ID", required = true)
            @PathVariable @NotNull UUID orderId,

            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {

        log.debug("Retrieving order history for: {}", orderId);

        Pageable pageable = PageRequest.of(page, size);
        PageResponse<OrderEventResponse> history = orderService.getOrderHistory(orderId, pageable);

        return ResponseEntity.ok(history);
    }
}
