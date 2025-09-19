package com.example.order.mapper;

import com.example.order.dto.response.OrderStatisticsResponse;
import com.example.order.dto.response.ProductAnalyticsResponse;
import com.example.order.dto.response.InventorySummaryResponse;
import com.example.order.repository.custom.OrderRepositoryCustom;
import org.mapstruct.*;

import java.time.LocalDateTime;

/**
 * MapStruct mapper for analytics and statistics DTOs.
 */
@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface AnalyticsMapper {

    /**
     * Convert OrderStatistics to OrderStatisticsResponse
     */
    @Mapping(target = "periodStart", source = "startDate")
    @Mapping(target = "periodEnd", source = "endDate")
    OrderStatisticsResponse toResponse(OrderRepositoryCustom.OrderStatistics statistics,
                                     LocalDateTime startDate,
                                     LocalDateTime endDate);

    /**
     * Convert Object array from repository query to ProductAnalyticsResponse
     */
    default ProductAnalyticsResponse toProductAnalyticsResponse(Object[] result) {
        if (result == null || result.length < 6) {
            return null;
        }

        return new ProductAnalyticsResponse(
            (java.util.UUID) result[0],
            (String) result[1],
            ((Number) result[2]).longValue(),
            (java.math.BigDecimal) result[3],
            ((Number) result[4]).longValue(),
            result[5] != null ? ((Number) result[5]).doubleValue() : 0.0,
            (LocalDateTime) result[6]
        );
    }

    /**
     * Convert Object array from inventory summary query to InventorySummaryResponse
     */
    default InventorySummaryResponse toInventorySummaryResponse(Object[] result) {
        if (result == null || result.length < 6) {
            return null;
        }

        return new InventorySummaryResponse(
            ((Number) result[0]).longValue(),
            ((Number) result[1]).longValue(),
            ((Number) result[2]).longValue(),
            ((Number) result[3]).longValue(),
            (java.math.BigDecimal) result[4],
            (java.math.BigDecimal) result[5]
        );
    }
}
