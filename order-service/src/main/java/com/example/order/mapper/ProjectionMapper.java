package com.example.order.mapper;

import com.example.order.dto.response.OrderSummaryResponse;
import com.example.order.repository.projection.OrderProjections;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * Mapper for converting repository projections to DTOs.
 * This provides an optimized mapping path for projection-based queries.
 */
@Mapper(componentModel = "spring")
public interface ProjectionMapper {

    /**
     * Convert OrderSummaryProjection to OrderSummaryResponse
     */
    @Mapping(target = "itemCount", source = "orderLineCount")
    OrderSummaryResponse toSummaryResponse(OrderProjections.OrderSummaryProjection projection);

    /**
     * Convert list of OrderSummaryProjection to list of OrderSummaryResponse
     */
    List<OrderSummaryResponse> toSummaryResponseList(List<OrderProjections.OrderSummaryProjection> projections);

    /**
     * Convert CustomerOrderProjection to OrderSummaryResponse
     */
    @Mapping(target = "itemCount", source = "itemCount")
    @Mapping(target = "customerId", expression = "java(java.util.UUID.randomUUID())") // Placeholder for missing field
    OrderSummaryResponse toSummaryResponse(OrderProjections.CustomerOrderProjection projection);

    /**
     * Convert list of CustomerOrderProjection to list of OrderSummaryResponse
     */
    List<OrderSummaryResponse> toCustomerOrderSummaryList(List<OrderProjections.CustomerOrderProjection> projections);
}
