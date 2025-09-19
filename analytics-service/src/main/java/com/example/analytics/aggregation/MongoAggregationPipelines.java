package com.example.analytics.aggregation;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.*;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.*;

/**
 * Sample MongoDB aggregation pipelines for analytics reporting
 * These demonstrate advanced MongoDB aggregation features for business intelligence
 */
@Component
public class MongoAggregationPipelines {

    private final MongoTemplate mongoTemplate;

    public MongoAggregationPipelines(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Advanced aggregation pipeline for top-selling products in the last 7 days
     * This pipeline demonstrates:
     * - Date filtering with $match
     * - Grouping and aggregation with $group
     * - Computed fields with $addFields
     * - Sorting and limiting results
     * - Complex expressions for performance scoring
     */
    public List<Map> getTopSellingProductsLast7Days() {
        LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);
        LocalDate today = LocalDate.now();

        Aggregation aggregation = newAggregation(
            // Stage 1: Filter documents for the last 7 days
            match(Criteria.where("date").gte(sevenDaysAgo).lte(today)),

            // Stage 2: Group by productId and calculate aggregated metrics
            group("productId")
                .sum("quantitySold").as("totalQuantitySold")
                .sum("revenue").as("totalRevenue")
                .avg("quantitySold").as("avgDailyQuantity")
                .max("quantitySold").as("maxDailyQuantity")
                .min("quantitySold").as("minDailyQuantity")
                .count().as("activeDays"),

            // Stage 3: Add computed fields and performance metrics
            addFields()
                .addField("productId").withValue("$_id")
                .addField("revenuePerUnit").withValue(
                    ArithmeticOperators.Divide.valueOf("$totalRevenue").divideBy("$totalQuantitySold")
                )
                .addField("consistencyScore").withValue(
                    ArithmeticOperators.Divide.valueOf("$minDailyQuantity").divideBy("$maxDailyQuantity")
                )
                .addField("performanceScore").withValue(
                    ArithmeticOperators.Multiply.valueOf(
                        ArithmeticOperators.Add.valueOf("$totalQuantitySold").add("$totalRevenue")
                    ).multiplyBy("$consistencyScore")
                ).build(),

            // Stage 4: Filter out products with low activity (less than 3 active days)
            match(Criteria.where("activeDays").gte(3)),

            // Stage 5: Sort by performance score descending
            sort(Sort.Direction.DESC, "performanceScore"),

            // Stage 6: Limit to top 10 products
            limit(10),

            // Stage 7: Project final output shape
            project()
                .and("productId").as("productId")
                .and("totalQuantitySold").as("totalQuantitySold")
                .and("totalRevenue").as("totalRevenue")
                .and("avgDailyQuantity").as("avgDailyQuantity")
                .and("revenuePerUnit").as("revenuePerUnit")
                .and("consistencyScore").as("consistencyScore")
                .and("performanceScore").as("performanceScore")
                .and("activeDays").as("activeDays")
        );

        return mongoTemplate.aggregate(aggregation, "product_sales", Map.class).getMappedResults();
    }

    /**
     * Revenue trend analysis aggregation pipeline
     * Groups sales data by week and calculates growth trends
     */
    public List<Map> getWeeklyRevenueTrends(LocalDate fromDate, LocalDate toDate) {
        Aggregation aggregation = newAggregation(
            // Filter by date range
            match(Criteria.where("date").gte(fromDate).lte(toDate)),

            // Add week field for grouping
            addFields()
                .addField("year").withValue(DateOperators.Year.yearOf("$date"))
                .addField("week").withValue(DateOperators.IsoWeek.isoWeek("$date"))
                .build(),

            // Group by year and week
            group(Fields.fields("year", "week"))
                .sum("totalAmount").as("weeklyRevenue")
                .sum("orderCount").as("weeklyOrders")
                .first("year").as("year")
                .first("week").as("week"),

            // Sort by year and week
            sort(Sort.Direction.ASC, "year", "week"),

            // Add previous week revenue for growth calculation
            addFields()
                .addField("weekId").withValue(
                    ArithmeticOperators.Add.valueOf(
                        ArithmeticOperators.Multiply.valueOf("$year").multiplyBy(100)
                    ).add("$week")
                ).build(),

            // Project final results
            project()
                .and("year").as("year")
                .and("week").as("week")
                .and("weeklyRevenue").as("weeklyRevenue")
                .and("weeklyOrders").as("weeklyOrders")
                .and("weekId").as("weekId")
        );

        return mongoTemplate.aggregate(aggregation, "daily_sales", Map.class).getMappedResults();
    }

    /**
     * Product category performance analysis
     * This would require additional product category data
     */
    public List<Map> getProductCategoryPerformance(LocalDate fromDate, LocalDate toDate) {
        // This pipeline assumes we have product category lookup data
        Aggregation aggregation = newAggregation(
            // Filter by date range
            match(Criteria.where("date").gte(fromDate).lte(toDate)),

            // Lookup product details (would require product collection)
            lookup("products", "productId", "_id", "productDetails"),

            // Unwind product details
            unwind("productDetails"),

            // Group by category
            group("productDetails.category")
                .sum("quantitySold").as("totalQuantity")
                .sum("revenue").as("totalRevenue")
                .avg("revenue").as("avgRevenue")
                .count().as("uniqueProducts"),

            // Add performance metrics
            addFields()
                .addField("category").withValue("$_id")
                .addField("revenuePerProduct").withValue(
                    ArithmeticOperators.Divide.valueOf("$totalRevenue").divideBy("$uniqueProducts")
                ).build(),

            // Sort by total revenue
            sort(Sort.Direction.DESC, "totalRevenue")
        );

        return mongoTemplate.aggregate(aggregation, "product_sales", Map.class).getMappedResults();
    }
}
