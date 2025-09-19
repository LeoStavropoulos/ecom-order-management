package com.example.order.controller;

import com.example.order.dto.request.InventoryFilterRequest;
import com.example.order.dto.response.InventoryResponse;
import com.example.order.dto.response.PageResponse;
import com.example.order.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * REST Controller for Inventory Management API.
 * Provides endpoints for inventory checking and management.
 */
@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Inventory", description = "Inventory management operations")
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * Lists inventory items with optional filtering.
     *
     * @param searchTerm Optional search term for product name
     * @param lowStockOnly Filter for low stock items only
     * @param outOfStockOnly Filter for out of stock items only
     * @param page Page number (default 0)
     * @param size Page size (default 20)
     * @return Paginated inventory list
     */
    @GetMapping
    @Operation(summary = "List inventory items", description = "Retrieves inventory with optional filtering")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Inventory retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid filter parameters")
    })
    public ResponseEntity<PageResponse<InventoryResponse>> listInventory(
            @Parameter(description = "Search term for product name")
            @RequestParam(required = false) String searchTerm,

            @Parameter(description = "Filter for low stock items only")
            @RequestParam(defaultValue = "false") Boolean lowStockOnly,

            @Parameter(description = "Filter for out of stock items only")
            @RequestParam(defaultValue = "false") Boolean outOfStockOnly,

            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") Integer page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") Integer size) {

        log.debug("Listing inventory with filters - search: {}, lowStock: {}, outOfStock: {}",
                 searchTerm, lowStockOnly, outOfStockOnly);

        InventoryFilterRequest filterRequest = new InventoryFilterRequest(
            searchTerm,
            lowStockOnly,
            outOfStockOnly,
            true, // activeOnly
            null, // minQuantity
            null, // maxQuantity
            page,
            size
        );

        PageResponse<InventoryResponse> inventory = inventoryService.listInventory(filterRequest);
        return ResponseEntity.ok(inventory);
    }

    /**
     * Gets inventory for a specific product.
     *
     * @param productId Product ID
     * @return Inventory details
     */
    @GetMapping("/products/{productId}")
    @Operation(summary = "Get inventory for a product", description = "Retrieves inventory details for a specific product")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Inventory found"),
        @ApiResponse(responseCode = "404", description = "Product inventory not found")
    })
    public ResponseEntity<InventoryResponse> getProductInventory(
            @Parameter(description = "Product ID", required = true)
            @PathVariable UUID productId) {

        log.debug("Getting inventory for product: {}", productId);

        InventoryResponse inventory = inventoryService.getInventoryByProductId(productId);

        if (inventory != null) {
            return ResponseEntity.ok(inventory);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Checks if sufficient stock is available for a product.
     *
     * @param productId Product ID
     * @param quantity Required quantity
     * @return Stock availability status
     */
    @GetMapping("/products/{productId}/availability")
    @Operation(summary = "Check stock availability", description = "Checks if sufficient stock is available for a product")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Availability checked"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<Map<String, Object>> checkStockAvailability(
            @Parameter(description = "Product ID", required = true)
            @PathVariable UUID productId,

            @Parameter(description = "Required quantity", required = true)
            @RequestParam Integer quantity) {

        log.debug("Checking stock availability for product: {} quantity: {}", productId, quantity);

        boolean isAvailable = inventoryService.isStockAvailable(productId, quantity);
        Integer availableQuantity = inventoryService.getAvailableQuantity(productId);

        Map<String, Object> response = Map.of(
            "productId", productId,
            "requestedQuantity", quantity,
            "availableQuantity", availableQuantity,
            "isAvailable", isAvailable
        );

        return ResponseEntity.ok(response);
    }
}
