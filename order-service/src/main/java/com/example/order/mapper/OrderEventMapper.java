package com.example.order.mapper;

import com.example.order.domain.entity.OrderEvent;
import com.example.order.dto.response.OrderEventResponse;
import org.mapstruct.*;

import java.util.List;

/**
 * MapStruct mapper for OrderEvent entity and related DTOs.
 */
@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface OrderEventMapper {

    /**
     * Convert OrderEvent entity to OrderEventResponse
     */
    @Mapping(target = "orderId", source = "order.orderId")
    @Mapping(target = "eventType", source = "eventType", qualifiedByName = "eventTypeToString")
    OrderEventResponse toResponse(OrderEvent orderEvent);

    /**
     * Convert list of OrderEvent entities to list of OrderEventResponse
     */
    List<OrderEventResponse> toResponseList(List<OrderEvent> orderEvents);

    /**
     * Convert OrderEventType enum to String
     */
    @Named("eventTypeToString")
    default String eventTypeToString(OrderEvent.OrderEventType eventType) {
        return eventType != null ? eventType.name() : null;
    }
}
