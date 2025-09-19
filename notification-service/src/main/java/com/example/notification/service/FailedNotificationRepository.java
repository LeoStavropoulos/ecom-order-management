package com.example.notification.service;

import com.example.notification.domain.FailedNotification;

public interface FailedNotificationRepository {
    void save(FailedNotification failedNotification);
}
