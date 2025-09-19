package com.example.order.repository;

import com.example.order.domain.entity.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for Inventory entity with stock management operations
 * and concurrency control for inventory updates.
 */
@Repository
public interface InventoryRepository extends JpaRepository<Inventory, UUID> {

    /**
     * Find inventory by product ID
     */
    Optional<Inventory> findByProductId(UUID productId);

    /**
     * Find inventory by product ID with pessimistic lock for stock operations
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventory i WHERE i.productId = :productId AND i.active = true")
    Optional<Inventory> findByProductIdWithLock(@Param("productId") UUID productId);

    /**
     * Find inventory by SKU
     */
    Optional<Inventory> findBySkuAndActiveTrue(String sku);

    /**
     * Find all active inventory items
     */
    @Query("SELECT i FROM Inventory i WHERE i.active = true ORDER BY i.productName ASC")
    Page<Inventory> findActiveInventory(Pageable pageable);

    /**
     * Find inventory items with low stock (below minimum level)
     */
    @Query("""
            SELECT i FROM Inventory i 
            WHERE (i.availableQuantity + i.reservedQuantity) < i.minimumStockLevel 
            AND i.active = true 
            ORDER BY ((i.availableQuantity + i.reservedQuantity) - i.minimumStockLevel) ASC
            """)
    List<Inventory> findLowStockItems();

    /**
     * Find inventory items with insufficient available stock
     */
    @Query("""
            SELECT i FROM Inventory i 
            WHERE i.availableQuantity < :requiredQuantity 
            AND i.active = true 
            ORDER BY i.availableQuantity ASC
            """)
    List<Inventory> findInsufficientStock(@Param("requiredQuantity") Integer requiredQuantity);

    /**
     * Find inventory items with zero available stock
     */
    @Query("SELECT i FROM Inventory i WHERE i.availableQuantity = 0 AND i.active = true ORDER BY i.productName ASC")
    List<Inventory> findOutOfStockItems();

    /**
     * Find inventory items with reserved stock
     */
    @Query("SELECT i FROM Inventory i WHERE i.reservedQuantity > 0 AND i.active = true ORDER BY i.reservedQuantity DESC")
    Page<Inventory> findItemsWithReservedStock(Pageable pageable);

    /**
     * Find inventory by available quantity range
     */
    @Query("""
            SELECT i FROM Inventory i 
            WHERE i.availableQuantity BETWEEN :minQuantity AND :maxQuantity 
            AND i.active = true 
            ORDER BY i.availableQuantity DESC
            """)
    Page<Inventory> findByAvailableQuantityBetween(
            @Param("minQuantity") Integer minQuantity,
            @Param("maxQuantity") Integer maxQuantity,
            Pageable pageable);

    /**
     * Calculate total inventory value (available + reserved) * unit cost
     */
    @Query("""
            SELECT COALESCE(SUM((i.availableQuantity + i.reservedQuantity) * i.unitCost), 0) 
            FROM Inventory i 
            WHERE i.active = true 
            AND i.unitCost IS NOT NULL
            """)
    BigDecimal calculateTotalInventoryValue();

    /**
     * Calculate total available inventory value
     */
    @Query("""
            SELECT COALESCE(SUM(i.availableQuantity * i.unitCost), 0) 
            FROM Inventory i 
            WHERE i.active = true 
            AND i.unitCost IS NOT NULL
            """)
    BigDecimal calculateAvailableInventoryValue();

    /**
     * Count inventory items by stock status
     */
    @Query("""
            SELECT 
                COUNT(CASE WHEN i.availableQuantity = 0 THEN 1 END) as outOfStock,
                COUNT(CASE WHEN (i.availableQuantity + i.reservedQuantity) < i.minimumStockLevel THEN 1 END) as lowStock,
                COUNT(CASE WHEN i.availableQuantity > 0 THEN 1 END) as inStock
            FROM Inventory i 
            WHERE i.active = true
            """)
    Object[] getInventoryStockSummary();

    /**
     * Reserve stock atomically (used in service layer with @Transactional)
     */
    @Modifying
    @Query("""
            UPDATE Inventory i 
            SET i.availableQuantity = i.availableQuantity - :quantity,
                i.reservedQuantity = i.reservedQuantity + :quantity
            WHERE i.productId = :productId 
            AND i.availableQuantity >= :quantity 
            AND i.active = true
            """)
    int reserveStock(@Param("productId") UUID productId, @Param("quantity") Integer quantity);

    /**
     * Release reserved stock atomically
     */
    @Modifying
    @Query("""
            UPDATE Inventory i 
            SET i.availableQuantity = i.availableQuantity + :quantity,
                i.reservedQuantity = i.reservedQuantity - :quantity
            WHERE i.productId = :productId 
            AND i.reservedQuantity >= :quantity 
            AND i.active = true
            """)
    int releaseReservedStock(@Param("productId") UUID productId, @Param("quantity") Integer quantity);

    /**
     * Confirm sale by removing from reserved stock
     */
    @Modifying
    @Query("""
            UPDATE Inventory i 
            SET i.reservedQuantity = i.reservedQuantity - :quantity
            WHERE i.productId = :productId 
            AND i.reservedQuantity >= :quantity 
            AND i.active = true
            """)
    int confirmSale(@Param("productId") UUID productId, @Param("quantity") Integer quantity);

    /**
     * Find inventory items by product name containing text (case-insensitive)
     */
    @Query("""
            SELECT i FROM Inventory i 
            WHERE LOWER(i.productName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) 
            AND i.active = true 
            ORDER BY i.productName ASC
            """)
    Page<Inventory> findByProductNameContainingIgnoreCase(@Param("searchTerm") String searchTerm, Pageable pageable);

    /**
     * Find inventory items by multiple product IDs
     */
    @Query("SELECT i FROM Inventory i WHERE i.productId IN :productIds AND i.active = true")
    List<Inventory> findByProductIdIn(@Param("productIds") List<UUID> productIds);

    /**
     * Check if product has sufficient stock available
     */
    @Query("""
            SELECT CASE WHEN i.availableQuantity >= :requiredQuantity THEN true ELSE false END 
            FROM Inventory i 
            WHERE i.productId = :productId 
            AND i.active = true
            """)
    Boolean hasAvailableStock(@Param("productId") UUID productId, @Param("requiredQuantity") Integer requiredQuantity);

    /**
     * Get available quantity for a product
     */
    @Query("SELECT i.availableQuantity FROM Inventory i WHERE i.productId = :productId AND i.active = true")
    Optional<Integer> getAvailableQuantity(@Param("productId") UUID productId);
}
