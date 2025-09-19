package com.example.order.mapper;

import com.example.order.domain.entity.OrderLine;
import com.example.order.dto.request.CreateOrderLineRequest;
import com.example.order.dto.request.UpdateOrderLineRequest;
import com.example.order.dto.response.OrderLineResponse;
import org.mapstruct.*;

import java.util.List;

/**
 * MapStruct mapper for OrderLine entity and related DTOs.
 */
@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface OrderLineMapper {

    /**
     * Convert CreateOrderLineRequest to OrderLine entity
     */
    @Mapping(target = "orderLineId", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "lineTotal", ignore = true) // Calculated by entity
    @Mapping(target = "createdDate", ignore = true)
    OrderLine toEntity(CreateOrderLineRequest request);

    /**
     * Convert list of CreateOrderLineRequest to list of OrderLine entities
     */
    List<OrderLine> toEntityList(List<CreateOrderLineRequest> requests);

    /**
     * Convert OrderLine entity to OrderLineResponse
     */
    OrderLineResponse toResponse(OrderLine orderLine);

    /**
     * Convert list of OrderLine entities to list of OrderLineResponse
     */
    List<OrderLineResponse> toResponseList(List<OrderLine> orderLines);

    /**
     * Convert UpdateOrderLineRequest to OrderLine entity
     */
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "lineTotal", ignore = true) // Calculated by entity
    @Mapping(target = "createdDate", ignore = true)
    OrderLine toEntity(UpdateOrderLineRequest request);

    /**
     * Update OrderLine entity from UpdateOrderLineRequest
     */
    @Mapping(target = "orderLineId", ignore = true)
    @Mapping(target = "order", ignore = true)
    @Mapping(target = "lineTotal", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    void updateEntityFromRequest(UpdateOrderLineRequest request, @MappingTarget OrderLine orderLine);
}
