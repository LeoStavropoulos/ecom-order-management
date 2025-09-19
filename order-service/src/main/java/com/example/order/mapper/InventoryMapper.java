package com.example.order.mapper;

import com.example.order.domain.entity.Inventory;
import com.example.order.dto.response.InventoryResponse;
import org.mapstruct.*;

import java.util.List;

/**
 * MapStruct mapper for Inventory entity and related DTOs.
 */
@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface InventoryMapper {

    /**
     * Convert Inventory entity to InventoryResponse
     */
    @Mapping(target = "totalStock", source = ".", qualifiedByName = "calculateTotalStock")
    @Mapping(target = "isBelowMinimum", source = ".", qualifiedByName = "checkBelowMinimum")
    InventoryResponse toResponse(Inventory inventory);

    /**
     * Convert list of Inventory entities to list of InventoryResponse
     */
    List<InventoryResponse> toResponseList(List<Inventory> inventories);

    /**
     * Calculate total stock (available + reserved)
     */
    @Named("calculateTotalStock")
    default Integer calculateTotalStock(Inventory inventory) {
        if (inventory == null) return 0;
        return inventory.getTotalStock();
    }

    /**
     * Check if inventory is below minimum level
     */
    @Named("checkBelowMinimum")
    default Boolean checkBelowMinimum(Inventory inventory) {
        if (inventory == null) return false;
        return inventory.isBelowMinimumLevel();
    }
}
