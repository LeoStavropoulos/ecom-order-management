package com.example.order.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for order status progression scheduling.
 * Maps the order.status-progression configuration from application.yml.
 */
@Configuration
@ConfigurationProperties(prefix = "order.status-progression")
@Data
public class OrderStatusProgressionProperties {

    /**
     * Whether automatic status progression is enabled
     */
    private boolean enabled = true;

    /**
     * Interval to check for orders that need status progression (in milliseconds)
     */
    private long checkInterval = 30000; // 30 seconds

    /**
     * Maximum age of orders to process (in hours)
     */
    private int maxOrderAgeHours = 24;

    /**
     * Batch size for processing orders in each cycle
     */
    private int batchSize = 50;

    /**
     * Status progression delays configuration
     */
    private Delays delays = new Delays();

    @Data
    public static class Delays {
        /**
         * Delay from UNPROCESSED to PROCESSING (in minutes)
         */
        private int unprocessedToProcessing = 2;

        /**
         * Delay from PROCESSING to PROCESSED (in minutes)
         */
        private int processingToProcessed = 5;

        /**
         * Delay from PROCESSED to SHIPPED (in minutes)
         */
        private int processedToShipped = 10;
    }
}
