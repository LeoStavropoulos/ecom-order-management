package com.example.analytics.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Document(collection = "product_sales")
@CompoundIndexes({
    @CompoundIndex(name = "product_date_idx", def = "{'productId' : 1, 'date' : 1}", unique = true)
})
public class ProductSales {

    @Id
    private String id;

    private String productId;
    private LocalDate date;
    private Integer quantitySold;
    private BigDecimal revenue;

    public ProductSales() {}

    public ProductSales(String productId, LocalDate date, Integer quantitySold, BigDecimal revenue) {
        this.productId = productId;
        this.date = date;
        this.quantitySold = quantitySold;
        this.revenue = revenue;
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Integer getQuantitySold() {
        return quantitySold;
    }

    public void setQuantitySold(Integer quantitySold) {
        this.quantitySold = quantitySold;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public void setRevenue(BigDecimal revenue) {
        this.revenue = revenue;
    }

    public void addSale(Integer quantity, BigDecimal revenue) {
        this.quantitySold = this.quantitySold != null ? this.quantitySold + quantity : quantity;
        this.revenue = this.revenue != null ? this.revenue.add(revenue) : revenue;
    }
}
