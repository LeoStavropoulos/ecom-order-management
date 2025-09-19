package com.example.notification.config;

import com.example.notification.domain.NotificationChannel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

import java.util.Map;
import java.util.Set;

@Configuration
@EnableRetry
public class NotificationConfig {

    @Bean
    public Map<String, Set<NotificationChannel>> channelConfiguration() {
        return Map.of(
            "ORDER_CREATED", Set.of(NotificationChannel.EMAIL, NotificationChannel.SMS),
            "ORDER_UPDATED", Set.of(NotificationChannel.EMAIL),
            "ORDER_CANCELLED", Set.of(NotificationChannel.EMAIL, NotificationChannel.SMS),
            "ORDER_COMPLETED", Set.of(NotificationChannel.EMAIL, NotificationChannel.SMS)
        );
    }
}
