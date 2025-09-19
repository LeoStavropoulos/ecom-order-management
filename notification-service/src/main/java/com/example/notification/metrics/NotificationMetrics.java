package com.example.notification.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class NotificationMetrics {

    private final Counter notificationsProcessed;
    private final Counter notificationsSent;
    private final Counter notificationsFailed;
    private final Timer notificationProcessingTime;
    private final MeterRegistry meterRegistry;

    public NotificationMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.notificationsProcessed = Counter.builder("notifications.processed")
                .description("Total number of notifications processed")
                .tag("service", "notification")
                .register(meterRegistry);

        this.notificationsSent = Counter.builder("notifications.sent")
                .description("Total number of notifications sent successfully")
                .tag("service", "notification")
                .register(meterRegistry);

        this.notificationsFailed = Counter.builder("notifications.failed")
                .description("Total number of notifications that failed")
                .tag("service", "notification")
                .register(meterRegistry);

        this.notificationProcessingTime = Timer.builder("notifications.processing.time")
                .description("Time taken to process notifications")
                .tag("service", "notification")
                .register(meterRegistry);
    }

    public void incrementProcessed() {
        notificationsProcessed.increment();
    }

    public void incrementSent(String channel) {
        Counter.builder("notifications.sent")
                .tag("service", "notification")
                .tag("channel", channel)
                .register(meterRegistry)
                .increment();
    }

    public void incrementFailed(String channel, String reason) {
        Counter.builder("notifications.failed")
                .tag("service", "notification")
                .tag("channel", channel)
                .tag("reason", reason)
                .register(meterRegistry)
                .increment();
    }

    public Timer.Sample startTimer() {
        return Timer.start();
    }

    public void recordProcessingTime(Timer.Sample sample) {
        sample.stop(notificationProcessingTime);
    }
}
