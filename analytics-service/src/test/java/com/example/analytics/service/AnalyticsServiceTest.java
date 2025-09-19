package com.example.analytics.service;

import com.example.analytics.domain.DailySales;
import com.example.analytics.domain.ProductSales;
import com.example.analytics.domain.OrderStatusSummary;
import com.example.analytics.repository.DailySalesRepository;
import com.example.analytics.repository.ProductSalesRepository;
import com.example.analytics.repository.OrderStatusSummaryRepository;
import com.example.common.event.OrderCreatedEvent;
import com.example.common.event.OrderItem;
import com.example.common.event.OrderProcessedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private DailySalesRepository dailySalesRepository;

    @Mock
    private ProductSalesRepository productSalesRepository;

    @Mock
    private OrderStatusSummaryRepository orderStatusSummaryRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void shouldProcessOrderCreatedEventSuccessfully() {
        // Given
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        OrderItem item1 = new OrderItem("product-1", 2, BigDecimal.valueOf(25.00));
        OrderItem item2 = new OrderItem("product-2", 1, BigDecimal.valueOf(15.00));

        OrderCreatedEvent event = new OrderCreatedEvent(
                "order-123",
                "customer-456",
                Arrays.asList(item1, item2),
                BigDecimal.valueOf(65.00),
                "PENDING",
                now
        );

        when(dailySalesRepository.findByDate(today)).thenReturn(Optional.empty());
        when(productSalesRepository.findByProductIdAndDate("product-1", today)).thenReturn(Optional.empty());
        when(productSalesRepository.findByProductIdAndDate("product-2", today)).thenReturn(Optional.empty());
        when(orderStatusSummaryRepository.findByStatus("PENDING")).thenReturn(Optional.empty());

        // When
        analyticsService.processOrderCreatedEvent(event);

        // Then
        ArgumentCaptor<DailySales> dailySalesCaptor = ArgumentCaptor.forClass(DailySales.class);
        verify(dailySalesRepository).save(dailySalesCaptor.capture());

        DailySales savedDailySales = dailySalesCaptor.getValue();
        assertThat(savedDailySales.getDate()).isEqualTo(today);
        assertThat(savedDailySales.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(65.00));
        assertThat(savedDailySales.getOrderCount()).isEqualTo(1L);

        ArgumentCaptor<ProductSales> productSalesCaptor = ArgumentCaptor.forClass(ProductSales.class);
        verify(productSalesRepository, times(2)).save(productSalesCaptor.capture());

        ArgumentCaptor<OrderStatusSummary> statusCaptor = ArgumentCaptor.forClass(OrderStatusSummary.class);
        verify(orderStatusSummaryRepository).save(statusCaptor.capture());

        OrderStatusSummary savedStatus = statusCaptor.getValue();
        assertThat(savedStatus.getStatus()).isEqualTo("PENDING");
        assertThat(savedStatus.getCount()).isEqualTo(1L);
    }

    @Test
    void shouldProcessOrderProcessedEventSuccessfully() {
        // Given
        OrderProcessedEvent event = new OrderProcessedEvent(
                "order-123",
                "PENDING",
                "CONFIRMED",
                LocalDateTime.now()
        );

        OrderStatusSummary pendingStatus = new OrderStatusSummary("PENDING", 5L);
        OrderStatusSummary confirmedStatus = new OrderStatusSummary("CONFIRMED", 10L);

        when(orderStatusSummaryRepository.findByStatus("PENDING")).thenReturn(Optional.of(pendingStatus));
        when(orderStatusSummaryRepository.findByStatus("CONFIRMED")).thenReturn(Optional.of(confirmedStatus));

        // When
        analyticsService.processOrderProcessedEvent(event);

        // Then
        verify(orderStatusSummaryRepository, times(2)).save(any(OrderStatusSummary.class));
        assertThat(pendingStatus.getCount()).isEqualTo(4L); // Decremented
        assertThat(confirmedStatus.getCount()).isEqualTo(11L); // Incremented
    }

    @Test
    void shouldUpdateExistingDailySales() {
        // Given
        LocalDate today = LocalDate.now();
        DailySales existingSales = new DailySales(today, BigDecimal.valueOf(100.00), 2L);

        OrderItem item = new OrderItem("product-1", 1, BigDecimal.valueOf(25.00));
        OrderCreatedEvent event = new OrderCreatedEvent(
                "order-123",
                "customer-456",
                Arrays.asList(item),
                BigDecimal.valueOf(25.00),
                "PENDING",
                LocalDateTime.now()
        );

        when(dailySalesRepository.findByDate(today)).thenReturn(Optional.of(existingSales));
        when(productSalesRepository.findByProductIdAndDate(any(), any())).thenReturn(Optional.empty());
        when(orderStatusSummaryRepository.findByStatus(any())).thenReturn(Optional.empty());

        // When
        analyticsService.processOrderCreatedEvent(event);

        // Then
        ArgumentCaptor<DailySales> captor = ArgumentCaptor.forClass(DailySales.class);
        verify(dailySalesRepository).save(captor.capture());

        DailySales updated = captor.getValue();
        assertThat(updated.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(125.00));
        assertThat(updated.getOrderCount()).isEqualTo(3L);
    }
}
