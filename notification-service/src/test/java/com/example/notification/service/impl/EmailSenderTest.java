package com.example.notification.service.impl;

import com.example.notification.domain.NotificationChannel;
import com.example.notification.domain.NotificationRequest;
import com.example.notification.service.NotificationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailSenderTest {

    @TempDir
    Path tempDir;

    private EmailSender emailSender;

    @BeforeEach
    void setUp() {
        emailSender = new EmailSender();
        ReflectionTestUtils.setField(emailSender, "outputFile", tempDir.resolve("emails.log").toString());
        ReflectionTestUtils.setField(emailSender, "failureRate", 0.0); // No failures for tests
    }

    @Test
    void shouldSendEmailNotificationSuccessfully() throws Exception {
        // Given
        NotificationRequest request = new NotificationRequest(
            "notif-123",
            "customer-456",
            "order-789",
            NotificationChannel.EMAIL,
            "Order Confirmation",
            "Your order has been created",
            "corr-abc"
        );

        // When
        emailSender.send(request);

        // Then
        Path emailFile = tempDir.resolve("emails.log");
        assertThat(Files.exists(emailFile)).isTrue();

        String content = Files.readString(emailFile);
        assertThat(content).contains("customer-456");
        assertThat(content).contains("order-789");
        assertThat(content).contains("Order Confirmation");
        assertThat(content).contains("corr-abc");
    }

    @Test
    void shouldRetryOnFailureWithHighFailureRate() {
        // Given
        ReflectionTestUtils.setField(emailSender, "failureRate", 1.0); // Always fail

        NotificationRequest request = new NotificationRequest(
            "notif-123",
            "customer-456",
            "order-789",
            NotificationChannel.EMAIL,
            "Order Confirmation",
            "Your order has been created",
            "corr-abc"
        );

        // When/Then
        assertThatThrownBy(() -> emailSender.send(request))
            .isInstanceOf(NotificationException.class)
            .hasMessageContaining("Email service temporarily unavailable");
    }
}
