package com.example.common.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.Gauge;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Utility class for custom business metrics instrumentation
 */
@Component
public class BusinessMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter orderCreatedCounter;
    private final Counter orderProcessedCounter;
    private final Counter orderFailedCounter;
    private final Timer orderProcessingTimer;
    private final AtomicLong activeOrdersGauge = new AtomicLong(0);

    public BusinessMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        // Counters for business events
        this.orderCreatedCounter = Counter.builder("orders.created")
            .description("Total number of orders created")
            .register(meterRegistry);

        this.orderProcessedCounter = Counter.builder("orders.processed")
            .description("Total number of orders processed successfully")
            .register(meterRegistry);

        this.orderFailedCounter = Counter.builder("orders.failed")
            .description("Total number of failed order operations")
            .register(meterRegistry);

        // Timer for processing duration
        this.orderProcessingTimer = Timer.builder("orders.processing.duration")
            .description("Time taken to process orders")
            .register(meterRegistry);

        // Gauge for active orders
        Gauge.builder("orders.active", activeOrdersGauge, AtomicLong::doubleValue)
            .description("Number of currently active orders")
            .register(meterRegistry);
    }

    public void incrementOrdersCreated() {
        orderCreatedCounter.increment();
        activeOrdersGauge.incrementAndGet();
    }

    public void incrementOrdersProcessed() {
        orderProcessedCounter.increment();
        activeOrdersGauge.decrementAndGet();
    }

    public void incrementOrdersFailed() {
        orderFailedCounter.increment();
    }

    public Timer.Sample startOrderProcessingTimer() {
        return Timer.start(meterRegistry);
    }

    public void stopOrderProcessingTimer(Timer.Sample sample) {
        sample.stop(orderProcessingTimer);
    }

    public void recordOrderProcessingTime(Runnable operation) {
        orderProcessingTimer.record(operation);
    }

    public Counter createCustomCounter(String name, String description, String... tags) {
        return Counter.builder(name)
            .description(description)
            .tags(tags)
            .register(meterRegistry);
    }

    public Timer createCustomTimer(String name, String description, String... tags) {
        return Timer.builder(name)
            .description(description)
            .tags(tags)
            .register(meterRegistry);
    }
}
