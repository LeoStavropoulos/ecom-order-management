package com.example.common.observability;

import org.apache.kafka.clients.producer.ProducerInterceptor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Kafka Producer Interceptor that automatically adds correlation ID to message headers
 */
public class CorrelationIdProducerInterceptor<K, V> implements ProducerInterceptor<K, V> {

    private static final Logger logger = LoggerFactory.getLogger(CorrelationIdProducerInterceptor.class);

    @Override
    public ProducerRecord<K, V> onSend(ProducerRecord<K, V> record) {
        String correlationId = CorrelationIdFilter.getCurrentCorrelationId();

        if (correlationId != null) {
            // Add correlation ID to message headers
            record.headers().add(CorrelationIdFilter.CORRELATION_ID_HEADER,
                               correlationId.getBytes(StandardCharsets.UTF_8));

            logger.debug("Added correlation ID {} to Kafka message for topic: {}",
                        correlationId, record.topic());
        } else {
            logger.warn("No correlation ID found in MDC when sending message to topic: {}",
                       record.topic());
        }

        return record;
    }

    @Override
    public void onAcknowledgement(RecordMetadata metadata, Exception exception) {
        // Optional: Add metrics or logging for message acknowledgement
        if (exception != null) {
            logger.error("Failed to send message to topic: {}, partition: {}",
                        metadata != null ? metadata.topic() : "unknown",
                        metadata != null ? metadata.partition() : -1,
                        exception);
        }
    }

    @Override
    public void close() {
        // Cleanup if needed
    }

    @Override
    public void configure(Map<String, ?> configs) {
        // Configuration if needed
    }
}
