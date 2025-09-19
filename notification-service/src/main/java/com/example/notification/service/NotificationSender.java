package com.example.notification.service;

import com.example.notification.domain.NotificationRequest;

public interface NotificationSender {
    void send(NotificationRequest request) throws NotificationException;
}
