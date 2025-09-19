# E-Commerce Order Management System

A distributed microservices system for e-commerce order management built with Spring Boot, Kafka, PostgreSQL, and MongoDB. The system demonstrates event-driven architecture, CQRS patterns, and reliable message processing using the transactional outbox pattern.

## Services Overview

### Core Services

- **Order Service** (Port 8082): Manages order lifecycle, inventory validation, and publishes domain events
- **Notification Service** (Port 8083): Consumes order events and sends notifications (email/SMS simulation)
- **Analytics Service** (Port 8081): Aggregates order data for reporting and business intelligence
- **Common Library**: Shared DTOs, events, and utilities across all services

### Infrastructure Components

- **PostgreSQL**: Order service database with transactional outbox
- **MongoDB**: Analytics data storage for reporting
- **Apache Kafka**: Event streaming platform for inter-service communication
- **Zookeeper**: Kafka cluster coordination

## Architecture Highlights

- **Event-Driven Architecture**: Services communicate through Kafka events
- **Transactional Outbox Pattern**: Ensures reliable event publishing
- **CQRS**: Separation of command (order-service) and query (analytics-service) concerns
- **Observability**: Correlation IDs, metrics, and health checks
- **Resilience**: Retry mechanisms and circuit breaker patterns

## Prerequisites

- **Java 17** or higher
- **Docker** and **Docker Compose**
- **Git**

## Quick Start

### 1. Start Infrastructure

```bash
# Start PostgreSQL, MongoDB, Kafka, and Zookeeper
docker compose -f infra/docker-compose.yml up -d

# Verify all containers are running
docker compose -f infra/docker-compose.yml ps
```

### 2. Build the Project

```bash
# Build all services
./gradlew clean build

# Or build individual services
./gradlew :order-service:build
./gradlew :notification-service:build
./gradlew :analytics-service:build
```

### 3. Run Services

#### Option A: Run all services with Gradle (Recommended for development)

```bash
# Terminal 1 - Order Service
./gradlew :order-service:bootRun

# Terminal 2 - Notification Service
./gradlew :notification-service:bootRun

# Terminal 3 - Analytics Service
./gradlew :analytics-service:bootRun
```

#### Option B: Run JAR files

```bash
# After building, run the JAR files
java -jar order-service/build/libs/order-service-0.0.1-SNAPSHOT.jar
java -jar notification-service/build/libs/notification-service-0.0.1-SNAPSHOT.jar
java -jar analytics-service/build/libs/analytics-service-0.0.1-SNAPSHOT.jar
```

### 4. Verify Services

Check that all services are running:

```bash
# Order Service
curl http://localhost:8082/actuator/health

# Notification Service
curl http://localhost:8083/actuator/health

# Analytics Service
curl http://localhost:8081/actuator/health
```

## Testing

### Run All Tests

```bash
# Run unit and integration tests for all services
./gradlew test

# Run tests with coverage report
./gradlew test jacocoTestReport

# Run specific service tests
./gradlew :order-service:test
./gradlew :notification-service:test
./gradlew :analytics-service:test
```

### Integration Testing

The project uses Testcontainers for integration testing with real databases and Kafka:

```bash
# Run integration tests (requires Docker)
./gradlew integrationTest
```

## API Documentation

### Swagger UI

Once services are running, access interactive API documentation:

- **Order Service**: http://localhost:8082/swagger-ui.html
- **Notification Service**: http://localhost:8083/swagger-ui.html
- **Analytics Service**: http://localhost:8081/swagger-ui.html

### OpenAPI Specs

- **Order Service**: http://localhost:8082/v3/api-docs
- **Analytics Service**: http://localhost:8081/v3/api-docs

## Monitoring and Observability

### Health Checks

```bash
# Service health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8081/actuator/health
```

### Metrics (Prometheus format)

```bash
# Order Service metrics
curl http://localhost:8082/actuator/prometheus

# Analytics Service metrics
curl http://localhost:8081/actuator/prometheus

# Notification Service metrics
curl http://localhost:8083/actuator/prometheus
```

### Application Info

```bash
# Service information
curl http://localhost:8082/actuator/info
curl http://localhost:8083/actuator/info
curl http://localhost:8081/actuator/info
```

## Example Usage

### Create an Order

```bash
curl -X POST http://localhost:8082/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "customer-123",
    "orderLines": [
      {
        "productId": "product-1",
        "quantity": 2,
        "unitPrice": 29.99
      },
      {
        "productId": "product-2",
        "quantity": 1,
        "unitPrice": 49.99
      }
    ]
  }'
```

### Get Order Details

```bash
# Replace {orderId} with actual order ID from creation response
curl http://localhost:8082/api/v1/orders/{orderId}
```

### Update Order Status

```bash
curl -X PATCH http://localhost:8082/api/v1/orders/{orderId}/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "PROCESSING",
    "reason": "Order validation completed"
  }'
```

### View Daily Sales Report

```bash
# Get sales report for date range
curl "http://localhost:8081/reports/daily-sales?from=2025-09-01&to=2025-09-30"
```

### View Order Status Summary

```bash
curl http://localhost:8081/reports/order-status-summary
```

### Check Notifications

```bash
# View recent notifications
curl http://localhost:8083/api/v1/notifications/recent
```

## Event Flow Demonstration

1. **Create Order**: POST to `/api/v1/orders` creates order and publishes `OrderCreatedEvent`
2. **Notification**: Notification service consumes event and simulates email/SMS
3. **Analytics**: Analytics service consumes event and updates reporting data
4. **Status Updates**: PATCH order status publishes `OrderStatusChangedEvent`
5. **Reports**: Query analytics service for aggregated data

## Configuration

### Environment Variables

Key environment variables for deployment:

```bash
# Database connections
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/public_db
SPRING_DATA_MONGODB_URI=mongodb://localhost:27017/analytics

# Kafka
SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Service ports
SERVER_PORT=8082  # order-service
SERVER_PORT=8083  # notification-service
SERVER_PORT=8081  # analytics-service
```

### Profiles

Available Spring profiles:

- `dev`: Development configuration (default)
- `test`: Test configuration with embedded databases
- `prod`: Production configuration

```bash
# Run with specific profile
./gradlew :order-service:bootRun --args='--spring.profiles.active=dev'
```

## Troubleshooting

### Common Issues

1. **Services fail to start**: Ensure Docker containers are running
2. **Database connection errors**: Check PostgreSQL/MongoDB containers
3. **Kafka connection issues**: Verify Kafka and Zookeeper are healthy
4. **Port conflicts**: Ensure ports 8081-8083, 5432, 27017, 9092 are available

### Logs

Service logs are available in:
- `order-service/logs/`
- `notification-service/logs/`
- `analytics-service/logs/`

### Reset Environment

```bash
# Stop all services
./gradlew --stop

# Stop and remove Docker containers
docker compose -f infra/docker-compose.yml down -v

# Restart infrastructure
docker compose -f infra/docker-compose.yml up -d
```

## Development

### Project Structure

```
├── common/                 # Shared libraries
├── order-service/         # Order management service
├── notification-service/  # Notification handling service
├── analytics-service/     # Reporting and analytics service
├── infra/                 # Docker Compose infrastructure
└── scripts/               # Demo and utility scripts
```

### Adding New Features

1. Define shared DTOs in `common/` module
2. Implement business logic in appropriate service
3. Add integration tests with Testcontainers
4. Update API documentation
5. Add monitoring and metrics

## Demo Script

Run the provided demo script to see the complete event flow:

```bash
./scripts/demo.sh
```

This script will:
1. Create sample orders
2. Show order status progression
3. Display notification logs
4. Query analytics reports

## Contributing

1. Follow Spring Boot best practices
2. Write comprehensive tests
3. Update documentation
4. Ensure proper error handling
5. Add appropriate logging and metrics

## License

This project is for demonstration purposes.
