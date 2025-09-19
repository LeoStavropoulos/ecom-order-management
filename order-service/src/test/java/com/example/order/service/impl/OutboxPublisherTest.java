package com.example.order.service.impl;

import com.example.order.domain.entity.Order;
import com.example.order.domain.entity.OrderEvent;
import com.example.order.domain.entity.OrderEventDlq;
import com.example.order.domain.event.OrderEventDto;
import com.example.order.repository.OrderEventDlqRepository;
import com.example.order.repository.OrderEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit test for OutboxPublisher
 */
@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private KafkaTemplate<String, OrderEventDto> kafkaTemplate;

    @Mock
    private OrderEventRepository orderEventRepository;

    @Mock
    private OrderEventDlqRepository dlqRepository;

    private OutboxPublisher outboxPublisher;

    @BeforeEach
    void setUp() {
        outboxPublisher = new OutboxPublisher(kafkaTemplate, orderEventRepository, dlqRepository);

        // Set configuration values using reflection
        ReflectionTestUtils.setField(outboxPublisher, "pageSize", 100);
        ReflectionTestUtils.setField(outboxPublisher, "maxRetryAttempts", 5);
        ReflectionTestUtils.setField(outboxPublisher, "retryBackoffMultiplier", 2.0);
        ReflectionTestUtils.setField(outboxPublisher, "initialRetryDelay", 1000L);
        ReflectionTestUtils.setField(outboxPublisher, "maxRetryDelay", 60000L);
        ReflectionTestUtils.setField(outboxPublisher, "orderEventsTopic", "order-events");
        ReflectionTestUtils.setField(outboxPublisher, "dlqTopic", "order-events-dlq");
    }

    @Test
    void shouldCalculateExponentialBackoff() {
        // When
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime firstRetry = outboxPublisher.calculateNextRetryTime(0);
        LocalDateTime secondRetry = outboxPublisher.calculateNextRetryTime(1);
        LocalDateTime thirdRetry = outboxPublisher.calculateNextRetryTime(2);

        // Then
        assertThat(firstRetry).isAfter(now);
        assertThat(secondRetry).isAfter(firstRetry);
        assertThat(thirdRetry).isAfter(secondRetry);
    }

    @Test
    void shouldGenerateCorrelationId() {
        // Given
        OrderEvent event = createTestOrderEvent();

        // When
        String correlationId = outboxPublisher.generateCorrelationId(event);

        // Then
        assertThat(correlationId).isNotNull();
        assertThat(correlationId).startsWith("order-event-");
        assertThat(correlationId).contains("-");
    }

    @Test
    void shouldProvideStats() {
        // Given
        when(orderEventRepository.countUnpublishedEvents()).thenReturn(10L);
        when(dlqRepository.countUnresolved()).thenReturn(2L);

        // When
        OutboxPublisher.OutboxPublisherStats stats = outboxPublisher.getStats();

        // Then
        assertThat(stats.getUnpublishedEventsCount()).isEqualTo(10L);
        assertThat(stats.getDlqEventsCount()).isEqualTo(2L);
        assertThat(stats.getEnabled()).isTrue();
        assertThat(stats.getMaxRetryAttempts()).isEqualTo(5);
        assertThat(stats.getPageSize()).isEqualTo(100);
    }

    @Test
    void shouldHandleStatsExceptionGracefully() {
        // Given
        when(orderEventRepository.countUnpublishedEvents()).thenThrow(new RuntimeException("DB error"));

        // When
        OutboxPublisher.OutboxPublisherStats stats = outboxPublisher.getStats();

        // Then
        assertThat(stats.getUnpublishedEventsCount()).isEqualTo(0L);
        assertThat(stats.getDlqEventsCount()).isEqualTo(0L);
        assertThat(stats.getEnabled()).isTrue();
    }

    @Test
    void shouldSkipPublishingWhenNoEvents() {
        // Given
        when(orderEventRepository.findUnpublishedEventsForUpdate(anyInt(), anyInt()))
                .thenReturn(Collections.emptyList());

        // When
        outboxPublisher.publishPendingEvents();

        // Then
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any(OrderEventDto.class));
    }

    @Test
    void shouldMoveFailedEventsToDlq() {
        // Given
        OrderEvent failedEvent = createTestOrderEvent();
        failedEvent.setRetryCount(5); // Exceeded max retries

        when(orderEventRepository.findEventsExceededMaxRetries(eq(5), any()))
                .thenReturn(Arrays.asList(failedEvent));

        // When
        outboxPublisher.handleFailedEvents();

        // Then
        verify(dlqRepository).save(any(OrderEventDlq.class));
        verify(orderEventRepository).save(failedEvent);
    }

    private OrderEvent createTestOrderEvent() {
        Order order = Order.builder()
                .orderId(UUID.randomUUID())
                .build();

        return OrderEvent.builder()
                .eventId(UUID.randomUUID())
                .order(order)
                .eventType(OrderEvent.OrderEventType.ORDER_CREATED)
                .eventData("{\"test\": \"data\"}")
                .processed(true)
                .published(false)
                .retryCount(0)
                .build();
    }
}
