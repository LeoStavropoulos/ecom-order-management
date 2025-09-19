package com.example.common.event;

import java.math.BigDecimal;

public class OrderCompletedEvent extends OrderEvent {
    private BigDecimal totalAmount;

    public OrderCompletedEvent() {}

    public OrderCompletedEvent(String orderId, String customerId, String correlationId, BigDecimal totalAmount) {
        super(orderId, customerId, correlationId);
        this.totalAmount = totalAmount;
    }

    @Override
    public String getEventType() {
        return "ORDER_COMPLETED";
    }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
}
