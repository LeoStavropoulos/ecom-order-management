package com.example.order.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Inventory entity for managing product stock levels and availability.
 * Supports stock validation and reservation for order processing.
 */
@Entity
@Table(name = "inventory",
    indexes = {
        @Index(name = "idx_inventory_product_id", columnList = "product_id", unique = true)
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_inventory_product", columnNames = "product_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "inventory_id")
    @EqualsAndHashCode.Include
    private UUID inventoryId;

    @NotNull
    @Column(name = "product_id", nullable = false, unique = true)
    private UUID productId;

    @Size(max = 255)
    @Column(name = "product_name", nullable = false)
    private String productName;

    @Size(max = 100)
    @Column(name = "sku", nullable = false)
    private String sku;

    @NotNull
    @Min(value = 0, message = "Available quantity cannot be negative")
    @Column(name = "available_quantity", nullable = false)
    private Integer availableQuantity;

    @NotNull
    @Min(value = 0, message = "Reserved quantity cannot be negative")
    @Column(name = "reserved_quantity", nullable = false)
    @Builder.Default
    private Integer reservedQuantity = 0;

    @NotNull
    @Min(value = 0, message = "Minimum stock level cannot be negative")
    @Column(name = "minimum_stock_level", nullable = false)
    @Builder.Default
    private Integer minimumStockLevel = 0;

    @DecimalMin(value = "0.0", inclusive = false)
    @Digits(integer = 8, fraction = 2)
    @Column(name = "unit_cost", precision = 10, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private Boolean active = true;

    @CreationTimestamp
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @UpdateTimestamp
    @Column(name = "last_modified", nullable = false)
    private LocalDateTime lastModified;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /**
     * Checks if the requested quantity is available for reservation
     */
    public boolean isAvailable(Integer requestedQuantity) {
        return active && availableQuantity >= requestedQuantity;
    }

    /**
     * Reserves the specified quantity for an order
     * @param quantity The quantity to reserve
     * @throws IllegalStateException if insufficient stock available
     */
    public void reserveStock(Integer quantity) {
        if (!isAvailable(quantity)) {
            throw new IllegalStateException(
                String.format("Insufficient stock for product %s. Available: %d, Requested: %d",
                    productId, availableQuantity, quantity)
            );
        }

        this.availableQuantity -= quantity;
        this.reservedQuantity += quantity;
    }

    /**
     * Releases reserved stock back to available inventory
     * @param quantity The quantity to release
     */
    public void releaseReservedStock(Integer quantity) {
        if (reservedQuantity < quantity) {
            throw new IllegalStateException(
                String.format("Cannot release more stock than reserved. Reserved: %d, Requested: %d",
                    reservedQuantity, quantity)
            );
        }

        this.reservedQuantity -= quantity;
        this.availableQuantity += quantity;
    }

    /**
     * Confirms the sale by removing from reserved stock (final stock deduction)
     * @param quantity The quantity to confirm as sold
     */
    public void confirmSale(Integer quantity) {
        if (reservedQuantity < quantity) {
            throw new IllegalStateException(
                String.format("Cannot confirm more stock than reserved. Reserved: %d, Requested: %d",
                    reservedQuantity, quantity)
            );
        }

        this.reservedQuantity -= quantity;
    }

    /**
     * Gets the total committed stock (not available for new orders)
     */
    public Integer getTotalCommittedStock() {
        return reservedQuantity;
    }

    /**
     * Gets the total stock (available + reserved)
     */
    public Integer getTotalStock() {
        return availableQuantity + reservedQuantity;
    }

    /**
     * Checks if stock is below minimum level
     */
    public boolean isBelowMinimumLevel() {
        return getTotalStock() < minimumStockLevel;
    }
}
