package com.example.common.event;

import java.time.LocalDateTime;

public class OrderProcessedEvent extends OrderEvent {

    private String previousStatus;
    private String newStatus;

    public OrderProcessedEvent() {}

    public OrderProcessedEvent(String orderId, String previousStatus, String newStatus, LocalDateTime timestamp) {
        super(orderId, null, null); // Use null for customerId and correlationId since they're not relevant for status changes
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        if (timestamp != null) {
            this.setTimestamp(timestamp.atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
    }

    @Override
    public String getEventType() {
        return "ORDER_PROCESSED";
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(String previousStatus) {
        this.previousStatus = previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    @Override
    public String toString() {
        return "OrderProcessedEvent{" +
                "orderId='" + getOrderId() + '\'' +
                ", previousStatus='" + previousStatus + '\'' +
                ", newStatus='" + newStatus + '\'' +
                ", timestamp=" + getTimestamp() +
                '}';
    }
}
