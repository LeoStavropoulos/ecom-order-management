package com.example.common.event;

public class OrderUpdatedEvent extends OrderEvent {
    private String previousStatus;
    private String newStatus;

    public OrderUpdatedEvent() {}

    public OrderUpdatedEvent(String orderId, String customerId, String correlationId, String previousStatus, String newStatus) {
        super(orderId, customerId, correlationId);
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
    }

    @Override
    public String getEventType() {
        return "ORDER_UPDATED";
    }

    public String getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(String previousStatus) { this.previousStatus = previousStatus; }

    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
}
