package com.example.common.event;

public class OrderCancelledEvent extends OrderEvent {
    private String reason;

    public OrderCancelledEvent() {}

    public OrderCancelledEvent(String orderId, String customerId, String correlationId, String reason) {
        super(orderId, customerId, correlationId);
        this.reason = reason;
    }

    @Override
    public String getEventType() {
        return "ORDER_CANCELLED";
    }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
