package com.example.order.mapper;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderLine;
import com.example.order.domain.entity.OrderStatus;
import com.example.order.dto.request.CreateOrderRequest;
import com.example.order.dto.request.CreateOrderLineRequest;
import com.example.order.dto.request.UpdateOrderRequest;
import com.example.order.dto.response.OrderResponse;
import com.example.order.dto.response.OrderSummaryResponse;
import org.mapstruct.*;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * MapStruct mapper for Order entity and related DTOs.
 * Handles conversion between domain entities and API DTOs with proper field mappings.
 */
@Mapper(
    componentModel = "spring",
    uses = {OrderLineMapper.class},
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface OrderMapper {

    /**
     * Convert CreateOrderRequest to Order entity
     */
    @Mapping(target = "orderId", ignore = true)
    @Mapping(target = "status", constant = "UNPROCESSED")
    @Mapping(target = "orderDate", ignore = true)
    @Mapping(target = "lastModified", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "deleted", constant = "false")
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "events", ignore = true)
    @Mapping(target = "orderLines", source = "orderLines", qualifiedByName = "createOrderLinesToEntities")
    Order toEntity(CreateOrderRequest request);

    /**
     * Convert Order entity to OrderResponse
     */
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "orderLines", source = "orderLines")
    OrderResponse toResponse(Order order);

    /**
     * Convert Order entity to OrderSummaryResponse
     */
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "itemCount", source = "orderLines", qualifiedByName = "calculateItemCount")
    OrderSummaryResponse toSummaryResponse(Order order);

    /**
     * Convert list of Orders to list of OrderSummaryResponse
     */
    List<OrderSummaryResponse> toSummaryResponseList(List<Order> orders);

    /**
     * Convert Page<Order> to list of OrderSummaryResponse (for PageResponse)
     */
    default List<OrderSummaryResponse> pageToSummaryResponseList(Page<Order> page) {
        return toSummaryResponseList(page.getContent());
    }

    /**
     * Update Order entity from UpdateOrderRequest
     */
    @Mapping(target = "orderId", ignore = true)
    @Mapping(target = "customerId", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "orderDate", ignore = true)
    @Mapping(target = "lastModified", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "events", ignore = true)
    @Mapping(target = "orderLines", ignore = true) // Handled separately in service layer
    void updateEntityFromRequest(UpdateOrderRequest request, @MappingTarget Order order);

    /**
     * Convert OrderStatus enum to String
     */
    @Named("statusToString")
    default String statusToString(OrderStatus status) {
        return status != null ? status.name() : null;
    }

    /**
     * Convert String to OrderStatus enum
     */
    default OrderStatus stringToStatus(String status) {
        return status != null ? OrderStatus.valueOf(status.toUpperCase()) : null;
    }

    /**
     * Calculate item count from order lines
     */
    @Named("calculateItemCount")
    default Integer calculateItemCount(List<OrderLine> orderLines) {
        return orderLines != null ? orderLines.size() : 0;
    }

    /**
     * Map create order line requests to entities (used by OrderLineMapper)
     */
    @Named("createOrderLinesToEntities")
    default List<OrderLine> createOrderLinesToEntities(List<CreateOrderLineRequest> requests) {
        // This will be handled by the OrderLineMapper
        return null;
    }
}
