package com.example.order.service.impl;

import com.example.order.domain.entity.Inventory;
import com.example.order.dto.request.InventoryFilterRequest;
import com.example.order.dto.response.InventoryResponse;
import com.example.order.dto.response.PageResponse;
import com.example.order.mapper.InventoryMapper;
import com.example.order.mapper.PageMapper;
import com.example.order.repository.InventoryRepository;
import com.example.order.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Implementation of InventoryService for inventory management operations.
 * Supports the OrderService with inventory validation and stock management.
 *
 * Transaction Management:
 * - Read operations use read-only transactions for optimal performance
 * - Write operations (if any) use proper transaction boundaries
 * - Consistent isolation levels across all operations
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryMapper inventoryMapper;
    private final PageMapper pageMapper;

    /**
     * Retrieves inventory information for a specific product.
     * Read-only operation with optimized transaction.
     */
    @Override
    @Transactional(
        readOnly = true,
        isolation = Isolation.READ_COMMITTED
    )
    public InventoryResponse getInventoryByProductId(UUID productId) {
        log.debug("Retrieving inventory for product: {}", productId);

        return inventoryRepository.findByProductId(productId)
            .map(inventoryMapper::toResponse)
            .orElse(null);
    }

    /**
     * Lists inventory items with filtering and pagination.
     * Read-only operation with optimized transaction.
     */
    @Override
    @Transactional(
        readOnly = true,
        isolation = Isolation.READ_COMMITTED
    )
    public PageResponse<InventoryResponse> listInventory(InventoryFilterRequest filterRequest) {
        log.debug("Listing inventory with filters: search={}, lowStock={}",
                 filterRequest.searchTerm(), filterRequest.lowStockOnly());

        Pageable pageable = PageRequest.of(
            filterRequest.page(),
            filterRequest.size(),
            Sort.by(Sort.Direction.ASC, "productName")
        );

        Page<Inventory> inventoryPage;

        if (filterRequest.lowStockOnly()) {
            List<Inventory> lowStockItems = inventoryRepository.findLowStockItems();
            // Convert to page manually for consistency
            inventoryPage = new org.springframework.data.domain.PageImpl<>(
                lowStockItems, pageable, lowStockItems.size()
            );
        } else if (filterRequest.outOfStockOnly()) {
            List<Inventory> outOfStockItems = inventoryRepository.findOutOfStockItems();
            inventoryPage = new org.springframework.data.domain.PageImpl<>(
                outOfStockItems, pageable, outOfStockItems.size()
            );
        } else if (filterRequest.searchTerm() != null && !filterRequest.searchTerm().trim().isEmpty()) {
            inventoryPage = inventoryRepository.findByProductNameContainingIgnoreCase(
                filterRequest.searchTerm(), pageable
            );
        } else {
            inventoryPage = inventoryRepository.findActiveInventory(pageable);
        }

        List<InventoryResponse> content = inventoryMapper.toResponseList(inventoryPage.getContent());
        return pageMapper.toPageResponse(inventoryPage, items -> content);
    }

    /**
     * Checks if sufficient stock is available for a product.
     * Read-only operation with optimized transaction.
     */
    @Override
    @Transactional(
        readOnly = true,
        isolation = Isolation.READ_COMMITTED
    )
    public boolean isStockAvailable(UUID productId, Integer requiredQuantity) {
        return inventoryRepository.hasAvailableStock(productId, requiredQuantity) == Boolean.TRUE;
    }

    /**
     * Gets current available quantity for a product.
     * Read-only operation with optimized transaction.
     */
    @Override
    @Transactional(
        readOnly = true,
        isolation = Isolation.READ_COMMITTED
    )
    public Integer getAvailableQuantity(UUID productId) {
        return inventoryRepository.getAvailableQuantity(productId).orElse(0);
    }
}
