package com.example.notification.service;

import com.example.common.event.OrderEvent;
import com.example.notification.domain.NotificationChannel;
import com.example.notification.domain.NotificationRequest;
import com.example.notification.domain.FailedNotification;
import com.example.notification.metrics.NotificationMetrics;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.retry.annotation.Recover;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationSender emailSender;
    private final NotificationSender smsSender;
    private final FailedNotificationRepository failedNotificationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Map<String, Set<NotificationChannel>> channelConfiguration;
    private final NotificationMetrics metrics;
    private final String dlqTopic;

    public NotificationService(
            @Qualifier("emailSender") NotificationSender emailSender,
            @Qualifier("smsSender") NotificationSender smsSender,
            FailedNotificationRepository failedNotificationRepository,
            KafkaTemplate<String, Object> kafkaTemplate,
            Map<String, Set<NotificationChannel>> channelConfiguration,
            NotificationMetrics metrics,
            @Value("${notification.dlq-topic:notification-dlq}") String dlqTopic) {
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.failedNotificationRepository = failedNotificationRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.channelConfiguration = channelConfiguration;
        this.metrics = metrics;
        this.dlqTopic = dlqTopic;
    }

    public void processOrderEvent(OrderEvent event) {
        Timer.Sample sample = metrics.startTimer();
        try {
            logger.info("Processing order event: {} for order {} [correlationId: {}]",
                    event.getEventType(), event.getOrderId(), event.getCorrelationId());

            metrics.incrementProcessed();
            Set<NotificationChannel> channels = determineChannels(event.getEventType());

            for (NotificationChannel channel : channels) {
                NotificationRequest request = createNotificationRequest(event, channel);
                sendNotification(request);
            }
        } finally {
            metrics.recordProcessingTime(sample);
        }
    }

    private Set<NotificationChannel> determineChannels(String eventType) {
        return channelConfiguration.getOrDefault(eventType, Set.of(NotificationChannel.EMAIL));
    }

    private NotificationRequest createNotificationRequest(OrderEvent event, NotificationChannel channel) {
        String subject = generateSubject(event);
        String content = generateContent(event);

        return new NotificationRequest(
                UUID.randomUUID().toString(),
                event.getCustomerId(),
                event.getOrderId(),
                channel,
                subject,
                content,
                event.getCorrelationId()
        );
    }

    private void sendNotification(NotificationRequest request) {
        try {
            NotificationSender sender = getSender(request.getChannel());
            sender.send(request);
            metrics.incrementSent(request.getChannel().name());
        } catch (NotificationException e) {
            logger.error("Failed to send notification after retries: {} [correlationId: {}]",
                    e.getMessage(), request.getCorrelationId());
            metrics.incrementFailed(request.getChannel().name(), "retry_exhausted");
            handlePermanentFailure(request, e.getMessage());
        }
    }

    @Recover
    public void handlePermanentFailure(NotificationRequest request, String errorMessage) {
        logger.error("Permanent failure for notification {} [correlationId: {}]",
                request.getId(), request.getCorrelationId());

        // Save to failed notifications store
        FailedNotification failedNotification = new FailedNotification(
                request.getId(),
                request.getCustomerId(),
                request.getOrderId(),
                request.getChannel(),
                request.getSubject(),
                request.getContent(),
                errorMessage,
                5, // max retry attempts
                request.getCorrelationId()
        );

        failedNotificationRepository.save(failedNotification);

        // Send to DLQ
        kafkaTemplate.send(dlqTopic, request.getOrderId(), request);
        logger.info("Sent failed notification to DLQ topic: {} [correlationId: {}]",
                dlqTopic, request.getCorrelationId());
    }

    private NotificationSender getSender(NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> emailSender;
            case SMS -> smsSender;
        };
    }

    private String generateSubject(OrderEvent event) {
        return switch (event.getEventType()) {
            case "ORDER_CREATED" -> "Order Confirmation - Order #" + event.getOrderId();
            case "ORDER_UPDATED" -> "Order Update - Order #" + event.getOrderId();
            case "ORDER_CANCELLED" -> "Order Cancelled - Order #" + event.getOrderId();
            case "ORDER_COMPLETED" -> "Order Completed - Order #" + event.getOrderId();
            default -> "Order Notification - Order #" + event.getOrderId();
        };
    }

    private String generateContent(OrderEvent event) {
        return switch (event.getEventType()) {
            case "ORDER_CREATED" -> "Your order has been successfully created and is being processed.";
            case "ORDER_UPDATED" -> "Your order status has been updated.";
            case "ORDER_CANCELLED" -> "Your order has been cancelled.";
            case "ORDER_COMPLETED" -> "Your order has been completed and is ready for delivery.";
            default -> "Your order has been updated.";
        };
    }
}
