package com.example.order.config;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.context.annotation.Bean;

import java.util.concurrent.Executor;

/**
 * Configuration for async processing, scheduled tasks, and configuration properties.
 * Enables the outbox pattern event processing, order status progression, and other background tasks.
 */
@Configuration
@EnableAsync
@EnableScheduling
@ConfigurationPropertiesScan(basePackages = "com.example.order.config")
public class AsyncConfiguration {

    /**
     * Task executor for async event processing.
     */
    @Bean(name = "eventProcessingExecutor")
    public Executor eventProcessingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("EventProcessing-");
        executor.initialize();
        return executor;
    }

    /**
     * Task executor for order status progression.
     */
    @Bean(name = "statusProgressionExecutor")
    public Executor statusProgressionExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("StatusProgression-");
        executor.initialize();
        return executor;
    }
}
