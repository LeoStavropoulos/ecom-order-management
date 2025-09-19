package com.example.order.controller;

import com.example.order.config.OrderStatusProgressionProperties;
import com.example.order.dto.response.OrderStatusProgressionConfigResponse;
import com.example.order.service.OrderStatusProgressionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * Management endpoint for order status progression monitoring and control.
 * Provides actuator endpoints for health monitoring and manual control.
 */
@RestController
@RequestMapping("/api/v1/management/status-progression")
@RequiredArgsConstructor
@Slf4j
public class OrderStatusProgressionController {

    private final OrderStatusProgressionService statusProgressionService;
    private final OrderStatusProgressionProperties properties;

    /**
     * Get current status progression configuration.
     */
    @GetMapping("/config")
    public ResponseEntity<OrderStatusProgressionConfigResponse> getConfiguration() {
        // Convert Spring configuration bean to serializable DTO
        OrderStatusProgressionConfigResponse.DelaysResponse delays =
            new OrderStatusProgressionConfigResponse.DelaysResponse(
                properties.getDelays().getUnprocessedToProcessing(),
                properties.getDelays().getProcessingToProcessed(),
                properties.getDelays().getProcessedToShipped()
            );

        OrderStatusProgressionConfigResponse config =
            new OrderStatusProgressionConfigResponse(
                properties.isEnabled(),
                properties.getCheckInterval(),
                properties.getMaxOrderAgeHours(),
                properties.getBatchSize(),
                delays
            );

        return ResponseEntity.ok(config);
    }

    /**
     * Get status progression statistics.
     */
    @GetMapping("/stats")
    public ResponseEntity<OrderStatusProgressionService.StatusProgressionStats> getStats() {
        return ResponseEntity.ok(statusProgressionService.getProgressionStats());
    }

    /**
     * Manually trigger status progression for all eligible orders.
     */
    @PostMapping("/trigger")
    public ResponseEntity<Map<String, String>> triggerProgression() {
        log.info("Manually triggering order status progression");

        try {
            statusProgressionService.processStatusProgression();
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Status progression triggered successfully"
            ));
        } catch (Exception e) {
            log.error("Failed to trigger status progression", e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", "Failed to trigger status progression: " + e.getMessage()
            ));
        }
    }

    /**
     * Manually progress a specific order.
     */
    @PostMapping("/orders/{orderId}/progress")
    public ResponseEntity<Map<String, Object>> progressOrder(@PathVariable UUID orderId) {
        log.info("Manually progressing order: {}", orderId);

        boolean result = statusProgressionService.progressOrder(orderId);

        if (result) {
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Order progressed successfully",
                "orderId", orderId
            ));
        } else {
            return ResponseEntity.badRequest().body(Map.of(
                "status", "failed",
                "message", "Order could not be progressed",
                "orderId", orderId
            ));
        }
    }

    /**
     * Health check for status progression service.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        OrderStatusProgressionService.StatusProgressionStats stats =
            statusProgressionService.getProgressionStats();

        return ResponseEntity.ok(Map.of(
            "status", "healthy",
            "enabled", properties.isEnabled(),
            "checkInterval", properties.getCheckInterval(),
            "stats", stats
        ));
    }
}

/**
 * Actuator endpoint for order status progression.
 */
@Endpoint(id = "order-status-progression")
@RequiredArgsConstructor
class OrderStatusProgressionEndpoint {

    private final OrderStatusProgressionService statusProgressionService;
    private final OrderStatusProgressionProperties properties;

    @ReadOperation
    public Map<String, Object> getStatusProgression() {
        // Create a safe configuration map that can be serialized
        Map<String, Object> configuration = Map.of(
            "enabled", properties.isEnabled(),
            "checkInterval", properties.getCheckInterval(),
            "maxOrderAgeHours", properties.getMaxOrderAgeHours(),
            "batchSize", properties.getBatchSize(),
            "delays", Map.of(
                "unprocessedToProcessing", properties.getDelays().getUnprocessedToProcessing(),
                "processingToProcessed", properties.getDelays().getProcessingToProcessed(),
                "processedToShipped", properties.getDelays().getProcessedToShipped()
            )
        );

        return Map.of(
            "enabled", properties.isEnabled(),
            "configuration", configuration,
            "statistics", statusProgressionService.getProgressionStats()
        );
    }

    @WriteOperation
    public Map<String, String> triggerProgression() {
        try {
            statusProgressionService.processStatusProgression();
            return Map.of("result", "triggered");
        } catch (Exception e) {
            return Map.of("result", "failed", "error", e.getMessage());
        }
    }
}
