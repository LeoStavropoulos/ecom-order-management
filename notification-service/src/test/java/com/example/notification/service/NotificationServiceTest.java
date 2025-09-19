package com.example.notification.service;

import com.example.common.event.OrderCreatedEvent;
import com.example.common.event.OrderItem;
import com.example.notification.domain.NotificationChannel;
import com.example.notification.domain.NotificationRequest;
import com.example.notification.metrics.NotificationMetrics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationSender emailSender;

    @Mock
    private NotificationSender smsSender;

    @Mock
    private FailedNotificationRepository failedNotificationRepository;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private NotificationMetrics notificationMetrics;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        Map<String, Set<NotificationChannel>> channelConfig = Map.of(
            "ORDER_CREATED", Set.of(NotificationChannel.EMAIL, NotificationChannel.SMS),
            "ORDER_UPDATED", Set.of(NotificationChannel.EMAIL)
        );

        notificationService = new NotificationService(
            emailSender,
            smsSender,
            failedNotificationRepository,
            kafkaTemplate,
            channelConfig,
            notificationMetrics,
            "notification-dlq"
        );
    }

    @Test
    void shouldProcessOrderCreatedEventWithBothChannels() throws NotificationException {
        // Given
        OrderItem item = new OrderItem("product-1", 1, new BigDecimal("100.00"));
        OrderCreatedEvent event = new OrderCreatedEvent(
            "order-123",
            "customer-456",
            Collections.singletonList(item),
            new BigDecimal("100.00"),
            "PENDING",
            LocalDateTime.now()
        );

        // When
        notificationService.processOrderEvent(event);

        // Then
        verify(emailSender).send(any(NotificationRequest.class));
        verify(smsSender).send(any(NotificationRequest.class));
        verify(notificationMetrics).incrementProcessed();
        verify(notificationMetrics, times(2)).incrementSent(any());
    }

    @Test
    void shouldHandlePermanentFailureAndSendToDLQ() throws NotificationException {
        // Given
        OrderItem item = new OrderItem("product-1", 1, new BigDecimal("100.00"));
        OrderCreatedEvent event = new OrderCreatedEvent(
            "order-123",
            "customer-456",
            Collections.singletonList(item),
            new BigDecimal("100.00"),
            "PENDING",
            LocalDateTime.now()
        );

        doThrow(new NotificationException("Email service down"))
            .when(emailSender).send(any(NotificationRequest.class));

        // When
        notificationService.processOrderEvent(event);

        // Then
        verify(failedNotificationRepository).save(any());
        verify(kafkaTemplate).send(eq("notification-dlq"), eq("order-123"), any(NotificationRequest.class));
        verify(notificationMetrics).incrementFailed(eq("EMAIL"), eq("retry_exhausted"));
    }

    @Test
    void shouldUseDefaultChannelForUnknownEventType() throws NotificationException {
        // Given
        OrderItem item = new OrderItem("product-1", 1, new BigDecimal("100.00"));
        OrderCreatedEvent event = new OrderCreatedEvent(
            "order-123",
            "customer-456",
            Collections.singletonList(item),
            new BigDecimal("100.00"),
            "PENDING",
            LocalDateTime.now()
        ) {
            @Override
            public String getEventType() {
                return "UNKNOWN_EVENT";
            }
        };

        // When
        notificationService.processOrderEvent(event);

        // Then
        verify(emailSender).send(any(NotificationRequest.class));
        verify(smsSender, never()).send(any(NotificationRequest.class));
        verify(notificationMetrics).incrementProcessed();
        verify(notificationMetrics).incrementSent(eq("EMAIL"));
    }
}
