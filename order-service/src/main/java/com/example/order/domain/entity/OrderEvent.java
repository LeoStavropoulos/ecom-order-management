package com.example.order.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * OrderEvent entity implementing the outbox pattern for reliable event publishing
 * and maintaining an audit trail of order modifications.
 */
@Entity
@Table(name = "order_events", indexes = {
    @Index(name = "idx_order_event_order_id", columnList = "order_id"),
    @Index(name = "idx_order_event_type", columnList = "event_type"),
    @Index(name = "idx_order_event_date", columnList = "event_date"),
    @Index(name = "idx_order_event_processed", columnList = "processed"),
    @Index(name = "idx_order_event_published", columnList = "published"),
    @Index(name = "idx_order_event_unpublished", columnList = "published, processed, next_retry_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class OrderEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "event_id")
    @EqualsAndHashCode.Include
    private UUID eventId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private OrderEventType eventType;

    @CreationTimestamp
    @Column(name = "event_date", nullable = false, updatable = false)
    private LocalDateTime eventDate;

    @Column(name = "event_data", columnDefinition = "TEXT")
    private String eventData;

    @Size(max = 1000)
    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "user_id")
    private UUID userId;

    @Size(max = 100)
    @Column(name = "user_name", length = 100)
    private String userName;

    @Column(name = "processed", nullable = false)
    @Builder.Default
    private Boolean processed = false;

    @Column(name = "processed_date")
    private LocalDateTime processedDate;

    @Column(name = "published", nullable = false)
    @Builder.Default
    private Boolean published = false;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Min(value = 0)
    @Column(name = "retry_count", nullable = false)
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "topic_name", length = 100)
    private String topicName;

    @Column(name = "partition_key", length = 255)
    private String partitionKey;

    /**
     * Marks the event as processed successfully
     */
    public void markAsProcessed() {
        this.processed = true;
        this.processedDate = LocalDateTime.now();
        this.errorMessage = null;
    }

    /**
     * Marks the event as successfully published to Kafka
     */
    public void markAsPublished() {
        this.published = true;
        this.publishedAt = LocalDateTime.now();
        this.errorMessage = null;
        this.nextRetryAt = null;
    }

    /**
     * Marks the event as failed with error message and schedules next retry
     */
    public void markAsFailed(String errorMessage, LocalDateTime nextRetryTime) {
        this.published = false;
        this.errorMessage = errorMessage;
        this.retryCount++;
        this.nextRetryAt = nextRetryTime;
    }

    /**
     * Checks if the event should be retried based on retry count
     */
    public boolean shouldRetry(int maxRetries) {
        return !published && retryCount < maxRetries;
    }

    /**
     * Checks if the event is ready for retry
     */
    public boolean isReadyForRetry() {
        return !published && nextRetryAt != null && LocalDateTime.now().isAfter(nextRetryAt);
    }

    /**
     * Checks if the event has exceeded max retry attempts
     */
    public boolean hasExceededMaxRetries(int maxRetries) {
        return retryCount >= maxRetries;
    }

    /**
     * Creates partition key for Kafka topic (typically order ID)
     */
    public String getKafkaPartitionKey() {
        return partitionKey != null ? partitionKey :
               (order != null ? order.getOrderId().toString() : eventId.toString());
    }

    /**
     * Order event types for audit trail and outbox pattern
     */
    public enum OrderEventType {
        ORDER_CREATED("Order was created"),
        ORDER_UPDATED("Order was updated"),
        ORDER_LINE_ADDED("Order line was added"),
        ORDER_LINE_UPDATED("Order line was updated"),
        ORDER_LINE_REMOVED("Order line was removed"),
        STATUS_CHANGED("Order status was changed"),
        ORDER_CANCELLED("Order was cancelled"),
        ORDER_DELETED("Order was soft deleted"),
        INVENTORY_RESERVED("Inventory was reserved for order"),
        INVENTORY_RELEASED("Reserved inventory was released"),
        PAYMENT_REQUESTED("Payment was requested"),
        PAYMENT_COMPLETED("Payment was completed"),
        SHIPMENT_CREATED("Shipment was created"),
        ORDER_SHIPPED("Order was shipped");

        private final String description;

        OrderEventType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
