# Observability & Monitoring Guide

## Overview

This document describes the comprehensive observability features implemented in the e-commerce order management system, including correlation ID propagation, structured logging, metrics collection, and health monitoring.

## Features Implemented

### 1. Correlation ID Propagation

**Components:**
- `CorrelationIdFilter` - HTTP filter that creates/extracts correlation IDs
- `CorrelationIdProducerInterceptor` - Kafka producer interceptor for adding correlation IDs to message headers
- `CorrelationIdConsumerInterceptor` - Kafka consumer interceptor for extracting correlation IDs from message headers
- `MdcTaskDecorator` - Ensures correlation ID propagation in async operations

**How it works:**
- HTTP requests receive a `X-Correlation-Id` header or one is generated automatically
- Correlation ID is stored in MDC (Mapped Diagnostic Context) for logging
- Kafka messages automatically include correlation ID in headers
- Async operations maintain correlation ID context

### 2. Structured Logging

**Components:**
- `logback-spring.xml` - JSON structured logging configuration
- Environment-specific logging profiles (local vs production)

**Features:**
- JSON format logs in non-local environments
- Human-readable logs for local development
- Automatic inclusion of correlation ID, trace ID, and span ID
- Rolling file appenders with size and time-based policies
- Async logging for better performance

**Log Sample (JSON format):**
```json
{
  "@timestamp": "2025-09-19T10:30:45.123Z",
  "@version": "1",
  "level": "INFO",
  "message": "Processing order 12345",
  "service": "order-service",
  "version": "1.0.0",
  "correlationId": "abc-123-def-456",
  "traceId": "789-ghi-012",
  "spanId": "345-jkl-678"
}
```

### 3. Spring Actuator Endpoints

**Enabled endpoints:**
- `/actuator/health` - Service health with custom business indicators
- `/actuator/metrics` - Application metrics
- `/actuator/prometheus` - Prometheus metrics endpoint
- `/actuator/env` - Environment properties
- `/actuator/info` - Application information

**Custom Health Indicators:**
- `BusinessOperationsHealthIndicator` - Monitors business operation health
- Tracks consecutive failures and time since last successful operation

### 4. Metrics Collection

**Components:**
- `BusinessMetrics` - Custom business metrics utility
- `ObservabilityConfig` - Metrics configuration with common tags

**Available Metrics:**
- `orders.created` - Counter of created orders
- `orders.processed` - Counter of processed orders
- `orders.failed` - Counter of failed operations
- `orders.processing.duration` - Timer for processing time
- `orders.active` - Gauge of active orders
- Standard HTTP request metrics
- Kafka producer/consumer metrics

### 5. Prometheus Integration

**Configuration:**
- Micrometer Prometheus registry enabled
- Metrics exported at `/actuator/prometheus`
- Custom tags for service identification
- Percentile histograms for detailed analysis

## Usage Examples

### 1. Accessing Correlation ID in Code

```java
@Service
public class OrderService {
    
    public void processOrder(OrderDto order) {
        String correlationId = CorrelationIdFilter.getCurrentCorrelationId();
        logger.info("Processing order {} with correlation ID {}", 
                   order.getId(), correlationId);
    }
}
```

### 2. Custom Metrics

```java
@Service
public class OrderProcessingService {
    
    @Autowired
    private BusinessMetrics businessMetrics;
    
    public void processOrder(Order order) {
        Timer.Sample sample = businessMetrics.startOrderProcessingTimer();
        
        try {
            // Process order
            businessMetrics.incrementOrdersProcessed();
        } catch (Exception e) {
            businessMetrics.incrementOrdersFailed();
            throw e;
        } finally {
            businessMetrics.stopOrderProcessingTimer(sample);
        }
    }
}
```

### 3. Async Operations with Correlation ID

```java
@Service
public class AsyncService {
    
    @Async("taskExecutor")
    public CompletableFuture<String> processAsync(String data) {
        // Correlation ID is automatically available here
        String correlationId = CorrelationIdFilter.getCurrentCorrelationId();
        logger.info("Async processing with correlation ID: {}", correlationId);
        return CompletableFuture.completedFuture("processed");
    }
}
```

## Service Endpoints

### Order Service (Port 8082)
- Health: `http://localhost:8082/actuator/health`
- Metrics: `http://localhost:8082/actuator/metrics`
- Prometheus: `http://localhost:8082/actuator/prometheus`
- Info: `http://localhost:8082/actuator/info`

### Notification Service (Port 8083)
- Health: `http://localhost:8083/actuator/health`
- Metrics: `http://localhost:8083/actuator/metrics`
- Prometheus: `http://localhost:8083/actuator/prometheus`
- Info: `http://localhost:8083/actuator/info`

### Analytics Service (Port 8084)
- Health: `http://localhost:8084/actuator/health`
- Metrics: `http://localhost:8084/actuator/metrics`
- Prometheus: `http://localhost:8084/actuator/prometheus`
- Info: `http://localhost:8084/actuator/info`

## Configuration

### Application Properties

Key observability configurations in `application.yml`:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: "*"
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: ${spring.application.name}
      version: ${spring.application.version}

logging:
  level:
    com.example: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level [%X{correlationId:-}] %logger{36} - %msg%n"
```

### Kafka Configuration

Correlation ID interceptors are configured in Kafka properties:

```yaml
spring:
  kafka:
    producer:
      properties:
        interceptor.classes: com.example.common.observability.CorrelationIdProducerInterceptor
    consumer:
      properties:
        interceptor.classes: com.example.common.observability.CorrelationIdConsumerInterceptor
```

## Monitoring Setup

### Prometheus Configuration

Add the following to your `prometheus.yml`:

```yaml
scrape_configs:
  - job_name: 'order-service'
    static_configs:
      - targets: ['localhost:8082']
    metrics_path: '/actuator/prometheus'
    
  - job_name: 'notification-service'
    static_configs:
      - targets: ['localhost:8083']
    metrics_path: '/actuator/prometheus'
    
  - job_name: 'analytics-service'
    static_configs:
      - targets: ['localhost:8084']
    metrics_path: '/actuator/prometheus'
```

### Grafana Dashboards

Key metrics to monitor:
- HTTP request rates and latencies
- Order processing metrics
- Kafka producer/consumer metrics
- JVM metrics (memory, GC, threads)
- Custom business metrics

### Log Aggregation

For centralized logging:
- Use ELK Stack (Elasticsearch, Logstash, Kibana)
- Configure Logstash to parse JSON logs
- Create Kibana dashboards for correlation ID tracking
- Set up alerts for error patterns

## Testing Observability

### 1. Test Correlation ID Propagation

```bash
# Send request with correlation ID
curl -H "X-Correlation-Id: test-123" http://localhost:8082/api/orders

# Check logs to verify correlation ID appears in all related log entries
```

### 2. Test Metrics Collection

```bash
# Create an order
curl -X POST http://localhost:8082/api/orders -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'

# Check metrics
curl http://localhost:8082/actuator/metrics/orders.created
```

### 3. Test Health Endpoints

```bash
# Check overall health
curl http://localhost:8082/actuator/health

# Check specific health indicator
curl http://localhost:8082/actuator/health/businessOperations
```

## Best Practices

1. **Always use correlation IDs** for request tracing
2. **Log structured data** for better searchability
3. **Monitor business metrics** not just technical metrics
4. **Set up alerts** for health check failures
5. **Use async logging** to avoid performance impact
6. **Tag metrics appropriately** for better organization
7. **Document custom metrics** and their business meaning

## Troubleshooting

### Common Issues

1. **Missing correlation ID in logs**: Check if MDC is being cleared properly in finally blocks
2. **Metrics not appearing**: Verify Micrometer dependencies and endpoint exposure
3. **Health checks failing**: Check custom health indicator logic
4. **Async operations losing context**: Ensure `MdcTaskDecorator` is configured

This observability setup provides comprehensive monitoring and tracing capabilities for the e-commerce order management system, enabling effective debugging, performance monitoring, and business insights.
