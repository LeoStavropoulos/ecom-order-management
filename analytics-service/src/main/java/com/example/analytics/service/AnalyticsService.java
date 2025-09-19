package com.example.analytics.service;

import com.example.analytics.domain.DailySales;
import com.example.analytics.domain.ProductSales;
import com.example.analytics.domain.OrderStatusSummary;
import com.example.analytics.repository.DailySalesRepository;
import com.example.analytics.repository.ProductSalesRepository;
import com.example.analytics.repository.OrderStatusSummaryRepository;
import com.example.common.event.OrderCreatedEvent;
import com.example.common.event.OrderProcessedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class AnalyticsService {

    private static final Logger logger = LoggerFactory.getLogger(AnalyticsService.class);

    private final DailySalesRepository dailySalesRepository;
    private final ProductSalesRepository productSalesRepository;
    private final OrderStatusSummaryRepository orderStatusSummaryRepository;

    public AnalyticsService(DailySalesRepository dailySalesRepository,
                           ProductSalesRepository productSalesRepository,
                           OrderStatusSummaryRepository orderStatusSummaryRepository) {
        this.dailySalesRepository = dailySalesRepository;
        this.productSalesRepository = productSalesRepository;
        this.orderStatusSummaryRepository = orderStatusSummaryRepository;
    }

    @Transactional
    public void processOrderCreatedEvent(OrderCreatedEvent event) {
        logger.info("Processing OrderCreatedEvent for order: {}", event.getOrderId());

        LocalDate orderDate = event.getCreatedAt().toLocalDate();

        // Update daily sales
        updateDailySales(orderDate, event.getTotalAmount());

        // Update product sales
        event.getItems().forEach(item ->
            updateProductSales(item.getProductId(), orderDate, item.getQuantity(),
                             item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))));

        // Update order status summary
        updateOrderStatusSummary(event.getStatus(), 1);

        logger.info("Successfully processed OrderCreatedEvent for order: {}", event.getOrderId());
    }

    @Transactional
    public void processOrderProcessedEvent(OrderProcessedEvent event) {
        logger.info("Processing OrderProcessedEvent for order: {}", event.getOrderId());

        // Update order status summary - decrement old status, increment new status
        updateOrderStatusSummary(event.getPreviousStatus(), -1);
        updateOrderStatusSummary(event.getNewStatus(), 1);

        logger.info("Successfully processed OrderProcessedEvent for order: {}", event.getOrderId());
    }

    private void updateDailySales(LocalDate date, BigDecimal amount) {
        DailySales dailySales = dailySalesRepository.findByDate(date)
            .orElse(new DailySales(date, BigDecimal.ZERO, 0L));

        dailySales.addSale(amount);
        dailySalesRepository.save(dailySales);

        logger.debug("Updated daily sales for date: {} with amount: {}", date, amount);
    }

    private void updateProductSales(String productId, LocalDate date, Integer quantity, BigDecimal revenue) {
        ProductSales productSales = productSalesRepository.findByProductIdAndDate(productId, date)
            .orElse(new ProductSales(productId, date, 0, BigDecimal.ZERO));

        productSales.addSale(quantity, revenue);
        productSalesRepository.save(productSales);

        logger.debug("Updated product sales for product: {} on date: {} with quantity: {} and revenue: {}",
                    productId, date, quantity, revenue);
    }

    private void updateOrderStatusSummary(String status, int increment) {
        OrderStatusSummary summary = orderStatusSummaryRepository.findByStatus(status)
            .orElse(new OrderStatusSummary(status, 0L));

        if (increment > 0) {
            summary.incrementCount();
        } else if (increment < 0) {
            summary.decrementCount();
        }

        orderStatusSummaryRepository.save(summary);

        logger.debug("Updated order status summary for status: {} with increment: {}", status, increment);
    }

    // Report methods
    public List<DailySales> getDailySalesReport(LocalDate fromDate, LocalDate toDate) {
        return dailySalesRepository.findByDateBetween(fromDate, toDate);
    }

    public List<ProductSales> getTopProductsReport(LocalDate fromDate, LocalDate toDate) {
        return productSalesRepository.findByDateBetween(fromDate, toDate);
    }

    public List<OrderStatusSummary> getOrdersByStatusReport() {
        return orderStatusSummaryRepository.findAll();
    }
}
