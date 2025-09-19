package com.example.analytics.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

@Document(collection = "order_status_summary")
public class OrderStatusSummary {

    @Id
    private String id;

    @Indexed(unique = true)
    private String status;

    private Long count;

    public OrderStatusSummary() {}

    public OrderStatusSummary(String status, Long count) {
        this.status = status;
        this.count = count;
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }

    public void incrementCount() {
        this.count = this.count != null ? this.count + 1 : 1L;
    }

    public void decrementCount() {
        this.count = this.count != null && this.count > 0 ? this.count - 1 : 0L;
    }
}
