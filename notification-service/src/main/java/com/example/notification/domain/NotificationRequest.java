package com.example.notification.domain;

import java.time.Instant;

public class NotificationRequest {
    private final String id;
    private final String customerId;
    private final String orderId;
    private final NotificationChannel channel;
    private final String subject;
    private final String content;
    private final String correlationId;
    private final Instant createdAt;

    public NotificationRequest(String id, String customerId, String orderId,
                             NotificationChannel channel, String subject,
                             String content, String correlationId) {
        this.id = id;
        this.customerId = customerId;
        this.orderId = orderId;
        this.channel = channel;
        this.subject = subject;
        this.content = content;
        this.correlationId = correlationId;
        this.createdAt = Instant.now();
    }

    // Getters
    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getOrderId() { return orderId; }
    public NotificationChannel getChannel() { return channel; }
    public String getSubject() { return subject; }
    public String getContent() { return content; }
    public String getCorrelationId() { return correlationId; }
    public Instant getCreatedAt() { return createdAt; }
}
