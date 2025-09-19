package com.example.common.observability;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Configuration for observability features including metrics customization
 */
@Configuration
public class ObservabilityConfig {

    @Bean
    public MeterRegistryCustomizer<MeterRegistry> metricsCommonTags(Environment environment) {
        String serviceName = environment.getProperty("spring.application.name", "unknown-service");
        String serviceVersion = environment.getProperty("spring.application.version", "unknown");

        return registry -> registry.config()
            .commonTags(
                "service", serviceName,
                "version", serviceVersion,
                "env", environment.getActiveProfiles().length > 0 ?
                    environment.getActiveProfiles()[0] : "default"
            );
    }

    @Bean
    public Timer.Builder customTimerBuilder() {
        return Timer.builder("custom.timer")
            .description("Custom timer for business operations")
            .publishPercentileHistogram(true)
            .percentilePrecision(2);
    }
}
