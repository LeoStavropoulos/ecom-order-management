package com.example.analytics.controller;

import com.example.analytics.domain.DailySales;
import com.example.analytics.domain.OrderStatusSummary;
import com.example.analytics.dto.TopProductReport;
import com.example.analytics.service.AnalyticsService;
import com.example.analytics.service.ReportingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportsController.class)
@SuppressWarnings("removal") // Suppress deprecation warnings for @MockBean
class ReportsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalyticsService analyticsService;

    @MockBean
    private ReportingService reportingService;

    @Test
    void shouldReturnDailySalesReport() throws Exception {
        // Given
        LocalDate from = LocalDate.of(2023, 1, 1);
        LocalDate to = LocalDate.of(2023, 1, 31);

        List<DailySales> mockReport = Arrays.asList(
                new DailySales(from, BigDecimal.valueOf(100.00), 2L),
                new DailySales(to, BigDecimal.valueOf(150.00), 3L)
        );

        when(analyticsService.getDailySalesReport(from, to)).thenReturn(mockReport);

        // When & Then
        mockMvc.perform(get("/reports/daily-sales")
                        .param("from", "2023-01-01")
                        .param("to", "2023-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].totalAmount").value(100.00))
                .andExpect(jsonPath("$[0].orderCount").value(2))
                .andExpect(jsonPath("$[1].totalAmount").value(150.00))
                .andExpect(jsonPath("$[1].orderCount").value(3));
    }

    @Test
    void shouldReturnTopProductsReport() throws Exception {
        // Given
        LocalDate from = LocalDate.of(2023, 1, 1);
        LocalDate to = LocalDate.of(2023, 1, 31);

        List<TopProductReport> mockReport = Arrays.asList(
                new TopProductReport("product-1", 100, BigDecimal.valueOf(2500.00)),
                new TopProductReport("product-2", 75, BigDecimal.valueOf(1875.00))
        );

        when(reportingService.getTopSellingProducts(from, to, 10)).thenReturn(mockReport);

        // When & Then
        mockMvc.perform(get("/reports/top-products")
                        .param("from", "2023-01-01")
                        .param("to", "2023-01-31")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].productId").value("product-1"))
                .andExpect(jsonPath("$[0].totalQuantity").value(100))
                .andExpect(jsonPath("$[0].totalRevenue").value(2500.00));
    }

    @Test
    void shouldReturnOrdersByStatusReport() throws Exception {
        // Given
        List<OrderStatusSummary> mockReport = Arrays.asList(
                new OrderStatusSummary("PENDING", 25L),
                new OrderStatusSummary("CONFIRMED", 150L),
                new OrderStatusSummary("SHIPPED", 75L)
        );

        when(analyticsService.getOrdersByStatusReport()).thenReturn(mockReport);

        // When & Then
        mockMvc.perform(get("/reports/orders-by-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].count").value(25));
    }

    @Test
    void shouldReturnBadRequestWhenFromDateIsAfterToDate() throws Exception {
        // When & Then
        mockMvc.perform(get("/reports/daily-sales")
                        .param("from", "2023-01-31")
                        .param("to", "2023-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("From date cannot be after to date"));
    }
}
