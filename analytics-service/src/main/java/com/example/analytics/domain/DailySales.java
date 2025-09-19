package com.example.analytics.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.math.BigDecimal;
import java.time.LocalDate;

@Document(collection = "daily_sales")
public class DailySales {

    @Id
    private String id;

    @Indexed(unique = true)
    private LocalDate date;

    private BigDecimal totalAmount;
    private Long orderCount;

    public DailySales() {}

    public DailySales(LocalDate date, BigDecimal totalAmount, Long orderCount) {
        this.date = date;
        this.totalAmount = totalAmount;
        this.orderCount = orderCount;
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public Long getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(Long orderCount) {
        this.orderCount = orderCount;
    }

    public void addSale(BigDecimal amount) {
        this.totalAmount = this.totalAmount != null ? this.totalAmount.add(amount) : amount;
        this.orderCount = this.orderCount != null ? this.orderCount + 1 : 1L;
    }
}
