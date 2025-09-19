# Notification Service

A resilient, scalable notification service that consumes order events from Kafka and sends notifications via multiple channels (Email, SMS) with comprehensive retry mechanisms and dead letter queue handling.

## Architecture Overview

The notification service follows a layered architecture with SOLID principles:

```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   Kafka Event   │───▶│  Event Consumer  │───▶│ Notification    │
│   (Order Events)│    │                  │    │ Service         │
└─────────────────┘    └──────────────────┘    └─────────────────┘
                                                         │
                              ┌─────────────────────────┼─────────────────────────┐
                              │                         │                         │
                              ▼                         ▼                         ▼
                    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
                    │   Email Sender  │    │   SMS Sender    │    │ Failed Notif.   │
                    │   (with retry)  │    │   (with retry)  │    │ Repository      │
                    └─────────────────┘    └─────────────────┘    └─────────────────┘
                              │                         │                         │
                              ▼                         ▼                         ▼
                    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
                    │ emails.log file │    │  sms.log file   │    │ failed-notif.   │
                    │                 │    │                 │    │ json file       │
                    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

## Features

### Core Functionality
- **Event-Driven Architecture**: Consumes order events from Kafka topics
- **Multi-Channel Notifications**: Supports EMAIL and SMS channels
- **Configurable Channel Mapping**: Different event types can use different notification channels
- **Resilience Patterns**: Exponential backoff retry with circuit breaker patterns
- **Dead Letter Queue**: Failed notifications are sent to DLQ for manual processing
- **Persistent Failure Tracking**: Failed notifications are stored for audit and replay

### Production Features
- **Structured Logging**: Correlation ID tracking across service boundaries
- **Health Checks**: Custom health indicators for Kafka connectivity
- **Metrics & Monitoring**: Micrometer metrics for notifications processed, sent, and failed
- **Configuration Profiles**: Environment-specific settings (dev, prod, test)
- **Graceful Error Handling**: Comprehensive exception handling strategy

## Quick Start

### Prerequisites
- Java 11+
- Apache Kafka
- Gradle

### Running the Service

1. **Start Kafka** (using Docker Compose):
```bash
cd infra
docker-compose up -d kafka
```

2. **Build and Run**:
```bash
./gradlew :notification-service:bootRun
```

3. **Run with specific profile**:
```bash
./gradlew :notification-service:bootRun --args='--spring.profiles.active=dev'
```

### Configuration

The service can be configured via `application.yml` or environment variables:

#### Key Configuration Properties

| Property | Description | Default |
|----------|-------------|---------|
| `notification.kafka.topic` | Kafka topic to consume order events | `order-events` |
| `notification.kafka.group-id` | Consumer group ID | `notification-service` |
| `notification.dlq-topic` | Dead letter queue topic | `notification-dlq` |
| `notification.email.failure-rate` | Simulated email failure rate | `0.3` |
| `notification.sms.failure-rate` | Simulated SMS failure rate | `0.2` |

#### Environment Variables

```bash
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export NOTIFICATION_TOPIC=order-events
export NOTIFICATION_GROUP_ID=notification-service
export SPRING_PROFILES_ACTIVE=prod
```

## API Documentation

### Health Checks

The service exposes health check endpoints:

- **Health**: `GET /actuator/health`
- **Detailed Health**: `GET /actuator/health/notificationService`
- **Metrics**: `GET /actuator/metrics`
- **Prometheus**: `GET /actuator/prometheus`

### Metrics

Available metrics:
- `notifications.processed`: Total notifications processed
- `notifications.sent`: Total notifications sent (by channel)
- `notifications.failed`: Total notifications failed (by channel and reason)
- `notifications.processing.time`: Processing time distribution

## Event Processing

### Supported Order Events

The service processes the following order event types:

1. **ORDER_CREATED**: Sends EMAIL + SMS notifications
2. **ORDER_UPDATED**: Sends EMAIL notification only
3. **ORDER_CANCELLED**: Sends EMAIL + SMS notifications
4. **ORDER_COMPLETED**: Sends EMAIL + SMS notifications

### Event Format

```json
{
  "eventType": "ORDER_CREATED",
  "orderId": "order-123",
  "customerId": "customer-456",
  "timestamp": "2025-09-18T10:30:00Z",
  "correlationId": "corr-789",
  "amount": 100.00,
  "status": "PENDING"
}
```

## Resilience & Error Handling

### Retry Configuration

- **Max Attempts**: 5
- **Initial Delay**: 1 second
- **Backoff Multiplier**: 2
- **Max Delay**: 30 seconds

### Failure Handling

1. **Transient Failures**: Automatically retried with exponential backoff
2. **Permanent Failures**: 
   - Sent to dead letter queue (`notification-dlq`)
   - Persisted to failed notifications store
   - Logged for monitoring and alerting

### Dead Letter Queue

Failed notifications are published to the `notification-dlq` topic with the original message payload for manual processing or replay.

## Testing

### Running Tests

```bash
# Unit tests
./gradlew :notification-service:test

# Integration tests with TestContainers
./gradlew :notification-service:integrationTest
```

### Test Coverage

- **Unit Tests**: Service layer, domain logic, and individual components
- **Integration Tests**: Kafka integration using TestContainers
- **Contract Tests**: Event serialization/deserialization

## Monitoring & Observability

### Logging

The service uses structured logging with correlation IDs:

```
2025-09-18 10:30:00.123 [main] INFO [corr-789] NotificationService - Processing order event: ORDER_CREATED for order order-123
```

### Metrics

Key metrics to monitor:
- Notification processing rate
- Channel-specific success/failure rates
- Processing latency
- DLQ message count

### Health Checks

- Kafka connectivity
- File system access for notification storage
- Overall service health

## File Outputs

### Notification Files

- **Email Notifications**: `notifications/emails.log`
- **SMS Notifications**: `notifications/sms.log`
- **Failed Notifications**: `notifications/failed-notifications.json`

### Log Files

- **Application Logs**: `logs/notification-service.log`

## Development

### Adding New Notification Channels

1. Create a new enum value in `NotificationChannel`
2. Implement the `NotificationSender` interface
3. Update the channel configuration in `NotificationConfig`
4. Add the sender to the factory method in `NotificationService`

### Example: Adding Push Notifications

```java
// 1. Add to enum
public enum NotificationChannel {
    EMAIL, SMS, PUSH
}

// 2. Implement sender
@Service("pushSender")
public class PushSender implements NotificationSender {
    // Implementation
}

// 3. Update configuration
@Bean
public Map<String, Set<NotificationChannel>> channelConfiguration() {
    return Map.of(
        "ORDER_CREATED", Set.of(EMAIL, SMS, PUSH)
        // ...
    );
}
```

## Deployment

### Docker

```dockerfile
FROM openjdk:11-jre-slim
COPY notification-service-*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

### Kubernetes

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: notification-service
spec:
  replicas: 3
  selector:
    matchLabels:
      app: notification-service
  template:
    metadata:
      labels:
        app: notification-service
    spec:
      containers:
      - name: notification-service
        image: notification-service:latest
        ports:
        - containerPort: 8083
        env:
        - name: KAFKA_BOOTSTRAP_SERVERS
          value: "kafka:9092"
        - name: SPRING_PROFILES_ACTIVE
          value: "prod"
```

## Troubleshooting

### Common Issues

1. **Kafka Connection Issues**
   - Check `KAFKA_BOOTSTRAP_SERVERS` configuration
   - Verify Kafka cluster is running and accessible

2. **High Failure Rate**
   - Check `notification.email.failure-rate` and `notification.sms.failure-rate` settings
   - Monitor external service dependencies

3. **DLQ Build-up**
   - Monitor DLQ topic for failed messages
   - Check notification service logs for error patterns
   - Consider implementing DLQ message replay mechanism

### Debugging

Enable debug logging:
```yaml
logging:
  level:
    com.example.notification: DEBUG
```

Monitor metrics and health endpoints for system status.
