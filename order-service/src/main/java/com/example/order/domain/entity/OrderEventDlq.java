package com.example.order.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Dead Letter Queue entity for order events that failed to publish after max retry attempts
 */
@Entity
@Table(name = "order_events_dlq", indexes = {
    @Index(name = "idx_order_event_dlq_original_event_id", columnList = "original_event_id"),
    @Index(name = "idx_order_event_dlq_order_id", columnList = "order_id"),
    @Index(name = "idx_order_event_dlq_created_at", columnList = "created_at"),
    @Index(name = "idx_order_event_dlq_resolved", columnList = "resolved")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class OrderEventDlq {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "dlq_id")
    @EqualsAndHashCode.Include
    private UUID dlqId;

    @Column(name = "original_event_id", nullable = false)
    private UUID originalEventId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private OrderEvent.OrderEventType eventType;

    @Column(name = "event_data", columnDefinition = "TEXT")
    private String eventData;

    @Column(name = "topic_name", length = 100)
    private String topicName;

    @Column(name = "partition_key", length = 255)
    private String partitionKey;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "final_error_message", columnDefinition = "TEXT")
    private String finalErrorMessage;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved", nullable = false)
    @Builder.Default
    private Boolean resolved = false;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolved_by")
    private String resolvedBy;

    @Size(max = 1000)
    @Column(name = "resolution_notes", length = 1000)
    private String resolutionNotes;

    /**
     * Creates a DLQ entry from a failed OrderEvent
     */
    public static OrderEventDlq fromOrderEvent(OrderEvent orderEvent, String finalError) {
        return OrderEventDlq.builder()
                .originalEventId(orderEvent.getEventId())
                .orderId(orderEvent.getOrder().getOrderId())
                .eventType(orderEvent.getEventType())
                .eventData(orderEvent.getEventData())
                .topicName(orderEvent.getTopicName())
                .partitionKey(orderEvent.getPartitionKey())
                .correlationId(orderEvent.getCorrelationId())
                .finalErrorMessage(finalError)
                .retryCount(orderEvent.getRetryCount())
                .build();
    }

    /**
     * Mark this DLQ entry as resolved
     */
    public void markAsResolved(String resolvedBy, String notes) {
        this.resolved = true;
        this.resolvedAt = LocalDateTime.now();
        this.resolvedBy = resolvedBy;
        this.resolutionNotes = notes;
    }
}
