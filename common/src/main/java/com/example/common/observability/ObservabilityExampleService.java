package com.example.common.observability;

import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Example service that demonstrates how to use all observability features together
 */
@Service
public class ObservabilityExampleService {

    private static final Logger logger = LoggerFactory.getLogger(ObservabilityExampleService.class);

    @Autowired
    private BusinessMetrics businessMetrics;

    @Autowired
    private BusinessOperationsHealthIndicator healthIndicator;

    /**
     * Example method that demonstrates comprehensive observability patterns
     */
    public void processBusinessOperation(String operationId) {
        String correlationId = CorrelationIdFilter.getCurrentCorrelationId();
        logger.info("Starting business operation with ID: {} and correlation ID: {}", operationId, correlationId);

        Timer.Sample sample = businessMetrics.startOrderProcessingTimer();

        try {
            // Simulate business logic
            performBusinessLogic(operationId);

            // Record success metrics
            businessMetrics.incrementOrdersProcessed();
            healthIndicator.recordSuccess();

            logger.info("Successfully completed business operation: {}", operationId);

        } catch (Exception e) {
            // Record failure metrics
            businessMetrics.incrementOrdersFailed();
            healthIndicator.recordFailure();

            logger.error("Failed to process business operation: {}", operationId, e);
            throw e;
        } finally {
            businessMetrics.stopOrderProcessingTimer(sample);
        }
    }

    /**
     * Example async method that maintains correlation ID context
     */
    @Async("taskExecutor")
    public CompletableFuture<String> processAsyncOperation(String operationId) {
        String correlationId = CorrelationIdFilter.getCurrentCorrelationId();
        logger.info("Processing async operation: {} with correlation ID: {}", operationId, correlationId);

        try {
            // Simulate async work
            Thread.sleep(1000);

            logger.info("Completed async operation: {}", operationId);
            return CompletableFuture.completedFuture("Operation " + operationId + " completed");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("Interrupted during async operation: {}", operationId, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Example method using custom metrics
     */
    public void processWithCustomMetrics(String category) {
        businessMetrics.recordOrderProcessingTime(() -> {
            logger.info("Processing operation in category: {}", category);
            // Simulate processing
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private void performBusinessLogic(String operationId) {
        // Simulate some business logic that might fail occasionally
        if (operationId.contains("fail")) {
            throw new RuntimeException("Simulated failure for operation: " + operationId);
        }

        // Simulate processing time
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
