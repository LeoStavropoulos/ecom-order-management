package com.example.analytics.controller;

import com.example.analytics.domain.DailySales;
import com.example.analytics.domain.OrderStatusSummary;
import com.example.analytics.dto.TopProductReport;
import com.example.analytics.service.AnalyticsService;
import com.example.analytics.service.ReportingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/reports")
@CrossOrigin(origins = "*")
@Validated
public class ReportsController {

    private static final Logger logger = LoggerFactory.getLogger(ReportsController.class);

    private final AnalyticsService analyticsService;
    private final ReportingService reportingService;

    public ReportsController(AnalyticsService analyticsService, ReportingService reportingService) {
        this.analyticsService = analyticsService;
        this.reportingService = reportingService;
    }

    /**
     * Get daily sales report for a date range
     * GET /reports/daily-sales?from=2023-01-01&to=2023-01-31
     */
    @GetMapping("/daily-sales")
    public ResponseEntity<List<DailySales>> getDailySalesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        logger.info("Fetching daily sales report from {} to {}", from, to);

        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From date cannot be after to date");
        }

        List<DailySales> report = analyticsService.getDailySalesReport(from, to);

        logger.info("Retrieved {} daily sales records", report.size());
        return ResponseEntity.ok(report);
    }

    /**
     * Get top-selling products report with MongoDB aggregation
     * GET /reports/top-products?from=2023-01-01&to=2023-01-31&limit=10
     */
    @GetMapping("/top-products")
    public ResponseEntity<List<TopProductReport>> getTopProductsReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {

        logger.info("Fetching top products report from {} to {} with limit {}", from, to, limit);

        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From date cannot be after to date");
        }

        List<TopProductReport> report = reportingService.getTopSellingProducts(from, to, limit);

        logger.info("Retrieved {} top product records", report.size());
        return ResponseEntity.ok(report);
    }

    /**
     * Get orders by status summary
     * GET /reports/orders-by-status
     */
    @GetMapping("/orders-by-status")
    public ResponseEntity<List<OrderStatusSummary>> getOrdersByStatusReport() {

        logger.info("Fetching orders by status report");

        List<OrderStatusSummary> report = analyticsService.getOrdersByStatusReport();

        logger.info("Retrieved {} order status records", report.size());
        return ResponseEntity.ok(report);
    }

    /**
     * Get product performance trends using advanced aggregation
     * GET /reports/product-trends?from=2023-01-01&to=2023-01-31
     */
    @GetMapping("/product-trends")
    public ResponseEntity<List<TopProductReport>> getProductTrends(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        logger.info("Fetching product performance trends from {} to {}", from, to);

        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From date cannot be after to date");
        }

        List<TopProductReport> report = reportingService.getProductPerformanceTrends(from, to);

        logger.info("Retrieved {} product trend records", report.size());
        return ResponseEntity.ok(report);
    }
}
