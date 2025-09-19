package com.example.notification.service.impl;

import com.example.notification.domain.FailedNotification;
import com.example.notification.service.FailedNotificationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Repository
public class FileBasedFailedNotificationRepository implements FailedNotificationRepository {
    private static final Logger logger = LoggerFactory.getLogger(FileBasedFailedNotificationRepository.class);
    private final ObjectMapper objectMapper;

    @Value("${notification.failed-notifications.file:notifications/failed-notifications.json}")
    private String failedNotificationsFile;

    public FileBasedFailedNotificationRepository() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public void save(FailedNotification failedNotification) {
        try {
            Path path = Paths.get(failedNotificationsFile);
            Files.createDirectories(path.getParent());

            String json = objectMapper.writeValueAsString(failedNotification) + System.lineSeparator();
            Files.write(path, json.getBytes(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            logger.info("Saved failed notification {} to file [correlationId: {}]",
                    failedNotification.getId(), failedNotification.getCorrelationId());
        } catch (IOException e) {
            logger.error("Failed to save failed notification {} to file: {} [correlationId: {}]",
                    failedNotification.getId(), e.getMessage(), failedNotification.getCorrelationId());
        }
    }
}
