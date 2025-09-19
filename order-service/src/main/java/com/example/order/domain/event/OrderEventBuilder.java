package com.example.order.domain.event;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderEvent;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain event builder for creating OrderEvent entities with proper context.
 * This utility class helps maintain consistency in event creation and
 * supports the outbox pattern implementation.
 */
public class OrderEventBuilder {

    public static OrderEvent createOrderCreatedEvent(Order order, UUID userId, String userName) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.ORDER_CREATED);
        event.setDescription("Order created with " + order.getOrderLines().size() + " items");
        event.setUserId(userId);
        event.setUserName(userName);
        event.setEventData(buildOrderCreatedEventData(order));
        return event;
    }

    public static OrderEvent createStatusChangedEvent(Order order, String previousStatus, UUID userId, String userName) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.STATUS_CHANGED);
        event.setDescription(String.format("Order status changed from %s to %s", previousStatus, order.getStatus()));
        event.setUserId(userId);
        event.setUserName(userName);
        event.setEventData(buildStatusChangeEventData(previousStatus, order.getStatus().toString()));
        return event;
    }

    public static OrderEvent createInventoryReservedEvent(Order order, UUID productId, Integer quantity) {
        OrderEvent event = new OrderEvent();
        event.setOrder(order);
        event.setEventType(OrderEvent.OrderEventType.INVENTORY_RESERVED);
        event.setDescription(String.format("Reserved %d units of product %s", quantity, productId));
        event.setEventData(buildInventoryEventData(productId, quantity));
        return event;
    }

    private static String buildOrderCreatedEventData(Order order) {
        return String.format("""
                {
                    "orderId": "%s",
                    "customerId": "%s",
                    "totalAmount": %s,
                    "orderLinesCount": %d,
                    "timestamp": "%s"
                }
                """,
                order.getOrderId(),
                order.getCustomerId(),
                order.getTotalAmount(),
                order.getOrderLines().size(),
                LocalDateTime.now()
        );
    }

    private static String buildStatusChangeEventData(String previousStatus, String newStatus) {
        return String.format("""
                {
                    "previousStatus": "%s",
                    "newStatus": "%s",
                    "timestamp": "%s"
                }
                """,
                previousStatus,
                newStatus,
                LocalDateTime.now()
        );
    }

    private static String buildInventoryEventData(UUID productId, Integer quantity) {
        return String.format("""
                {
                    "productId": "%s",
                    "quantity": %d,
                    "timestamp": "%s"
                }
                """,
                productId,
                quantity,
                LocalDateTime.now()
        );
    }
}
