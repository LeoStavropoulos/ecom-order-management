package com.example.common.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderCreatedEvent extends OrderEvent {
    private List<OrderItem> items;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime createdAt;

    public OrderCreatedEvent() {}

    public OrderCreatedEvent(String orderId, String customerId, List<OrderItem> items,
                           BigDecimal totalAmount, String status, LocalDateTime createdAt) {
        super(orderId, customerId, null); // Pass customerId to parent, correlationId can be null
        this.items = items;
        this.totalAmount = totalAmount;
        this.status = status;
        this.createdAt = createdAt;
        if (createdAt != null) {
            this.setTimestamp(createdAt.atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
    }

    @Override
    public String getEventType() {
        return "ORDER_CREATED";
    }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Backward compatibility
    public BigDecimal getAmount() { return totalAmount; }
    public void setAmount(BigDecimal amount) { this.totalAmount = amount; }
}
