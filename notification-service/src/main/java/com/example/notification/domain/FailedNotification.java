package com.example.notification.domain;

import java.time.Instant;

public class FailedNotification {
    private String id;
    private String customerId;
    private String orderId;
    private NotificationChannel channel;
    private String subject;
    private String content;
    private String errorMessage;
    private int retryCount;
    private Instant failedAt;
    private String correlationId;

    public FailedNotification() {}

    public FailedNotification(String id, String customerId, String orderId,
                            NotificationChannel channel, String subject,
                            String content, String errorMessage,
                            int retryCount, String correlationId) {
        this.id = id;
        this.customerId = customerId;
        this.orderId = orderId;
        this.channel = channel;
        this.subject = subject;
        this.content = content;
        this.errorMessage = errorMessage;
        this.retryCount = retryCount;
        this.correlationId = correlationId;
        this.failedAt = Instant.now();
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public NotificationChannel getChannel() { return channel; }
    public void setChannel(NotificationChannel channel) { this.channel = channel; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }

    public Instant getFailedAt() { return failedAt; }
    public void setFailedAt(Instant failedAt) { this.failedAt = failedAt; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
}
