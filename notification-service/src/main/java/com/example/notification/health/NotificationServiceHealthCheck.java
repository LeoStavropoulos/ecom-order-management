package com.example.notification.health;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class NotificationServiceHealthCheck {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public NotificationServiceHealthCheck(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public Map<String, Object> checkHealth() {
        try {
            // Check Kafka connectivity by creating and closing a producer
            kafkaTemplate.getProducerFactory().createProducer().close();

            return Map.of(
                "status", "UP",
                "kafka", "Connected",
                "service", "notification-service"
            );
        } catch (Exception e) {
            return Map.of(
                "status", "DOWN",
                "kafka", "Disconnected",
                "service", "notification-service",
                "error", e.getMessage()
            );
        }
    }
}
