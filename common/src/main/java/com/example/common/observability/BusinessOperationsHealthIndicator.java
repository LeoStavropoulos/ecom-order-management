package com.example.common.observability;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Custom health indicator that demonstrates how to create business-specific health checks
 */
@Component("businessOperations")
public class BusinessOperationsHealthIndicator implements HealthIndicator {

    private Instant lastSuccessfulOperation = Instant.now();
    private int consecutiveFailures = 0;
    private static final int MAX_CONSECUTIVE_FAILURES = 5;
    private static final Duration MAX_TIME_SINCE_LAST_SUCCESS = Duration.ofMinutes(10);

    @Override
    public Health health() {
        Duration timeSinceLastSuccess = Duration.between(lastSuccessfulOperation, Instant.now());

        if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
            return Health.down()
                .withDetail("consecutiveFailures", consecutiveFailures)
                .withDetail("maxAllowedFailures", MAX_CONSECUTIVE_FAILURES)
                .withDetail("lastSuccessfulOperation", lastSuccessfulOperation)
                .withDetail("reason", "Too many consecutive failures")
                .build();
        }

        if (timeSinceLastSuccess.compareTo(MAX_TIME_SINCE_LAST_SUCCESS) > 0) {
            return Health.down()
                .withDetail("timeSinceLastSuccess", timeSinceLastSuccess.toString())
                .withDetail("maxAllowedTime", MAX_TIME_SINCE_LAST_SUCCESS.toString())
                .withDetail("lastSuccessfulOperation", lastSuccessfulOperation)
                .withDetail("reason", "No successful operations for too long")
                .build();
        }

        return Health.up()
            .withDetail("consecutiveFailures", consecutiveFailures)
            .withDetail("timeSinceLastSuccess", timeSinceLastSuccess.toString())
            .withDetail("lastSuccessfulOperation", lastSuccessfulOperation)
            .withDetail("status", "All business operations are healthy")
            .build();
    }

    /**
     * Call this method when a business operation succeeds
     */
    public void recordSuccess() {
        this.lastSuccessfulOperation = Instant.now();
        this.consecutiveFailures = 0;
    }

    /**
     * Call this method when a business operation fails
     */
    public void recordFailure() {
        this.consecutiveFailures++;
    }
}
