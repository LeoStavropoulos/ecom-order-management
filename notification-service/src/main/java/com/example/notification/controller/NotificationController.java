package com.example.notification.controller;

import com.example.notification.domain.FailedNotification;
import com.example.notification.service.FailedNotificationRepository;
import com.example.notification.health.NotificationServiceHealthCheck;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final FailedNotificationRepository failedNotificationRepository;
    private final NotificationServiceHealthCheck healthCheck;

    public NotificationController(FailedNotificationRepository failedNotificationRepository,
                                NotificationServiceHealthCheck healthCheck) {
        this.failedNotificationRepository = failedNotificationRepository;
        this.healthCheck = healthCheck;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> getStatus() {
        return ResponseEntity.ok(Map.of(
            "service", "notification-service",
            "status", "running",
            "version", "1.0.0"
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getHealth() {
        Map<String, Object> health = healthCheck.checkHealth();
        return ResponseEntity.ok(health);
    }
}
