package com.example.analytics.service;

import com.example.analytics.domain.ProductSales;
import com.example.analytics.dto.TopProductReport;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.*;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;

@Service
public class ReportingService {

    private final MongoTemplate mongoTemplate;

    public ReportingService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Aggregation pipeline for top-selling products in the last N days
     * This demonstrates MongoDB aggregation capabilities for complex analytics
     */
    public List<TopProductReport> getTopSellingProducts(LocalDate fromDate, LocalDate toDate, int limit) {

        Aggregation aggregation = newAggregation(
            // Stage 1: Filter by date range
            match(Criteria.where("date").gte(fromDate).lte(toDate)),

            // Stage 2: Group by productId and sum quantities and revenue
            group("productId")
                .sum("quantitySold").as("totalQuantity")
                .sum("revenue").as("totalRevenue")
                .count().as("salesDays"),

            // Stage 3: Add computed fields
            addFields()
                .addField("productId").withValue("$_id")
                .addField("averageDailyQuantity").withValue(
                    ArithmeticOperators.Divide.valueOf("$totalQuantity").divideBy("$salesDays")
                ).build(),

            // Stage 4: Sort by total quantity descending
            sort(Sort.Direction.DESC, "totalQuantity"),

            // Stage 5: Limit results
            limit(limit),

            // Stage 6: Project final shape
            project()
                .and("productId").as("productId")
                .and("totalQuantity").as("totalQuantity")
                .and("totalRevenue").as("totalRevenue")
                .and("salesDays").as("salesDays")
                .and("averageDailyQuantity").as("averageDailyQuantity")
        );

        return mongoTemplate.aggregate(aggregation, ProductSales.class, TopProductReport.class)
                .getMappedResults();
    }

    /**
     * Alternative aggregation for product performance over time
     */
    public List<TopProductReport> getProductPerformanceTrends(LocalDate fromDate, LocalDate toDate) {

        Aggregation aggregation = newAggregation(
            // Filter by date range
            match(Criteria.where("date").gte(fromDate).lte(toDate)),

            // Group by product and calculate metrics
            group("productId")
                .sum("quantitySold").as("totalQuantity")
                .sum("revenue").as("totalRevenue")
                .avg("quantitySold").as("averageDailyQuantity")
                .first("date").as("firstSaleDate")
                .last("date").as("lastSaleDate"),

            // Add performance score calculation
            addFields()
                .addField("productId").withValue("$_id")
                .addField("performanceScore").withValue(
                    ArithmeticOperators.Multiply.valueOf("$totalQuantity").multiplyBy("$totalRevenue")
                ).build(),

            // Sort by performance score
            sort(Sort.Direction.DESC, "performanceScore")
        );

        return mongoTemplate.aggregate(aggregation, ProductSales.class, TopProductReport.class)
                .getMappedResults();
    }
}
