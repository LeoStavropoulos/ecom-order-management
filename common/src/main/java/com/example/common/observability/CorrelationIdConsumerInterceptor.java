package com.example.common.observability;

import org.apache.kafka.clients.consumer.ConsumerInterceptor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Kafka Consumer Interceptor that extracts correlation ID from message headers
 * and sets it in MDC for downstream processing
 */
public class CorrelationIdConsumerInterceptor<K, V> implements ConsumerInterceptor<K, V> {

    private static final Logger logger = LoggerFactory.getLogger(CorrelationIdConsumerInterceptor.class);

    @Override
    public ConsumerRecords<K, V> onConsume(ConsumerRecords<K, V> records) {
        for (ConsumerRecord<K, V> record : records) {
            extractAndSetCorrelationId(record);
        }
        return records;
    }

    @Override
    public void onCommit(Map<TopicPartition, OffsetAndMetadata> offsets) {
        // Optional: Add metrics or logging for offset commits
    }

    @Override
    public void close() {
        // Cleanup if needed
    }

    @Override
    public void configure(Map<String, ?> configs) {
        // Configuration if needed
    }

    private void extractAndSetCorrelationId(ConsumerRecord<K, V> record) {
        Header correlationHeader = record.headers().lastHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);

        if (correlationHeader != null && correlationHeader.value() != null) {
            String correlationId = new String(correlationHeader.value(), StandardCharsets.UTF_8);
            CorrelationIdFilter.setCorrelationId(correlationId);

            logger.debug("Extracted correlation ID {} from Kafka message for topic: {}",
                        correlationId, record.topic());
        } else {
            logger.warn("No correlation ID found in message headers for topic: {}, partition: {}, offset: {}",
                       record.topic(), record.partition(), record.offset());
        }
    }
}
