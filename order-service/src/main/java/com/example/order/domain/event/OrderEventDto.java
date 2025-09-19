package com.example.order.domain.event;

import com.example.order.domain.entity.OrderEvent;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO for order events published to Kafka topics
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEventDto {

    private UUID eventId;
    private UUID orderId;
    private String eventType;
    private String eventData;
    private String description;
    private UUID userId;
    private String userName;
    private String correlationId;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime eventDate;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime publishedAt;

    /**
     * Creates a DTO from OrderEvent entity
     */
    public static OrderEventDto fromEntity(OrderEvent orderEvent) {
        return OrderEventDto.builder()
                .eventId(orderEvent.getEventId())
                .orderId(orderEvent.getOrder().getOrderId())
                .eventType(orderEvent.getEventType().name())
                .eventData(orderEvent.getEventData())
                .description(orderEvent.getDescription())
                .userId(orderEvent.getUserId())
                .userName(orderEvent.getUserName())
                .correlationId(orderEvent.getCorrelationId())
                .eventDate(orderEvent.getEventDate())
                .publishedAt(LocalDateTime.now())
                .build();
    }
}
