package com.example.notification.consumer;

import com.example.common.event.OrderEvent;
import com.example.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {
    private static final Logger logger = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final NotificationService notificationService;

    public OrderEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
        topics = "${notification.kafka.topic:order-events}",
        groupId = "${notification.kafka.group-id:notification-service}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderEvent(
            @Payload OrderEvent orderEvent,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.RECEIVED_KEY) String key,
            Acknowledgment acknowledgment) {

        // Set correlation ID in MDC for structured logging
        MDC.put("correlationId", orderEvent.getCorrelationId());
        MDC.put("orderId", orderEvent.getOrderId());

        try {
            logger.info("Received order event: {} from topic: {}, partition: {}, key: {} [correlationId: {}]",
                    orderEvent.getEventType(), topic, partition, key, orderEvent.getCorrelationId());

            notificationService.processOrderEvent(orderEvent);

            // Manual acknowledgment after successful processing
            acknowledgment.acknowledge();

            logger.info("Successfully processed order event: {} [correlationId: {}]",
                    orderEvent.getEventType(), orderEvent.getCorrelationId());

        } catch (Exception e) {
            logger.error("Failed to process order event: {} [correlationId: {}]",
                    e.getMessage(), orderEvent.getCorrelationId(), e);
            // Don't acknowledge - let the error handler deal with it
            throw e;
        } finally {
            MDC.clear();
        }
    }
}
