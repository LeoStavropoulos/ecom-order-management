package com.example.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TopProductReport {

    private String productId;
    private Integer totalQuantity;
    private BigDecimal totalRevenue;
    private Integer salesDays;
    private Double averageDailyQuantity;
    private BigDecimal performanceScore;
    private LocalDate firstSaleDate;
    private LocalDate lastSaleDate;

    public TopProductReport() {}

    public TopProductReport(String productId, Integer totalQuantity, BigDecimal totalRevenue) {
        this.productId = productId;
        this.totalQuantity = totalQuantity;
        this.totalRevenue = totalRevenue;
    }

    // Getters and setters
    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public Integer getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(Integer totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public Integer getSalesDays() {
        return salesDays;
    }

    public void setSalesDays(Integer salesDays) {
        this.salesDays = salesDays;
    }

    public Double getAverageDailyQuantity() {
        return averageDailyQuantity;
    }

    public void setAverageDailyQuantity(Double averageDailyQuantity) {
        this.averageDailyQuantity = averageDailyQuantity;
    }

    public BigDecimal getPerformanceScore() {
        return performanceScore;
    }

    public void setPerformanceScore(BigDecimal performanceScore) {
        this.performanceScore = performanceScore;
    }

    public LocalDate getFirstSaleDate() {
        return firstSaleDate;
    }

    public void setFirstSaleDate(LocalDate firstSaleDate) {
        this.firstSaleDate = firstSaleDate;
    }

    public LocalDate getLastSaleDate() {
        return lastSaleDate;
    }

    public void setLastSaleDate(LocalDate lastSaleDate) {
        this.lastSaleDate = lastSaleDate;
    }
}
