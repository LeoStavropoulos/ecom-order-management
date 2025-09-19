package com.example.notification.service.impl;

import com.example.notification.domain.NotificationRequest;
import com.example.notification.service.NotificationException;
import com.example.notification.service.NotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Random;

@Service("emailSender")
public class EmailSender implements NotificationSender {
    private static final Logger logger = LoggerFactory.getLogger(EmailSender.class);
    private final Random random = new Random();

    @Value("${notification.email.output-file:notifications/emails.log}")
    private String outputFile;

    @Value("${notification.email.failure-rate:0.3}")
    private double failureRate;

    @Override
    @Retryable(
        value = {NotificationException.class},
        maxAttempts = 5,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public void send(NotificationRequest request) throws NotificationException {
        logger.info("Attempting to send email notification for order {} to customer {} [correlationId: {}]",
                request.getOrderId(), request.getCustomerId(), request.getCorrelationId());

        // Simulate potential failure
        if (random.nextDouble() < failureRate) {
            String errorMsg = "Email service temporarily unavailable";
            logger.warn("Email sending failed: {} [correlationId: {}]", errorMsg, request.getCorrelationId());
            throw new NotificationException(errorMsg);
        }

        try {
            // Simulate sending by writing to file
            writeToFile(request);
            logger.info("Email notification sent successfully for order {} [correlationId: {}]",
                    request.getOrderId(), request.getCorrelationId());
        } catch (IOException e) {
            String errorMsg = "Failed to write email notification to file: " + e.getMessage();
            logger.error("Email sending failed: {} [correlationId: {}]", errorMsg, request.getCorrelationId());
            throw new NotificationException(errorMsg, e);
        }
    }

    private void writeToFile(NotificationRequest request) throws IOException {
        Path path = Paths.get(outputFile);
        Files.createDirectories(path.getParent());

        String emailContent = String.format(
            "%s - EMAIL - Customer: %s, Order: %s, Subject: %s, Content: %s [correlationId: %s]%n",
            Instant.now(),
            request.getCustomerId(),
            request.getOrderId(),
            request.getSubject(),
            request.getContent(),
            request.getCorrelationId()
        );

        Files.write(path, emailContent.getBytes(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
