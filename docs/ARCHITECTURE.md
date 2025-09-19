# Architecture Documentation

## Overview

The E-Commerce Order Management System is a distributed microservices architecture designed to handle order processing, notifications, and analytics in a scalable, resilient manner. The system demonstrates modern architectural patterns including event-driven design, CQRS, and the transactional outbox pattern.

## System Architecture

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Order Service │    │Notification Svc │    │Analytics Service│
│    (Port 8082)  │    │   (Port 8083)   │    │   (Port 8081)   │
│                 │    │                 │    │                 │
│ ┌─────────────┐ │    │ ┌─────────────┐ │    │ ┌─────────────┐ │
│ │  REST API   │ │    │ │  Event      │ │    │ │  Reports    │ │
│ │             │ │    │ │  Consumer   │ │    │ │  API        │ │
│ └─────────────┘ │    │ └─────────────┘ │    │ └─────────────┘ │
│ ┌─────────────┐ │    │ ┌─────────────┐ │    │ ┌─────────────┐ │
│ │  Outbox     │ │    │ │ Notification│ │    │ │  Event      │ │
│ │  Publisher  │ │    │ │  Processor  │ │    │ │  Consumer   │ │
│ └─────────────┘ │    │ └─────────────┘ │    │ └─────────────┘ │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         │                       │                       │
         └───────────────────────┼───────────────────────┘
                                 │
                    ┌─────────────────┐
                    │  Apache Kafka   │
                    │   (Port 9092)   │
                    │                 │
                    │  order-events   │
                    │     topic       │
                    └─────────────────┘
                                 │
         ┌───────────────────────┼───────────────────────┐
         │                       │                       │
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   PostgreSQL    │    │   Zookeeper     │    │    MongoDB      │
│   (Port 5432)   │    │   (Port 2181)   │    │   (Port 27017)  │
│                 │    │                 │    │                 │
│ Orders Database │    │ Kafka Cluster   │    │ Analytics DB    │
│ Outbox Table    │    │ Coordination    │    │ Aggregated Data │
└─────────────────┘    └─────────────────┘    └─────────────────┘
```

## Design Decisions and Rationale

### 1. Event-Driven Architecture with Kafka

**Decision**: Use Apache Kafka as the central event streaming platform.

**Rationale**:
- **Decoupling**: Services communicate asynchronously without direct dependencies
- **Scalability**: Each service can scale independently based on load
- **Resilience**: System continues operating even if individual services are down
- **Event Sourcing**: Complete audit trail of all business events
- **Integration**: Easy to add new services that consume existing events

**Trade-offs**:
- Increased complexity in debugging distributed flows
- Eventual consistency between services
- Additional infrastructure requirements

### 2. Transactional Outbox Pattern

**Decision**: Implement the transactional outbox pattern in the order service.

**Rationale**:
- **Reliability**: Ensures events are published atomically with database changes
- **Consistency**: Prevents lost events due to service failures
- **Exactly-once semantics**: Avoids duplicate event processing
- **Durability**: Events are persisted before publishing

**Implementation**:
```java
@Transactional
public Order createOrder(CreateOrderRequest request) {
    // 1. Save order to database
    Order order = orderRepository.save(newOrder);
    
    // 2. Save event to outbox table (same transaction)
    OutboxEvent event = new OutboxEvent(OrderCreatedEvent);
    outboxRepository.save(event);
    
    // 3. Background publisher reads outbox and publishes to Kafka
    return order;
}
```

### 3. CQRS (Command Query Responsibility Segregation)

**Decision**: Separate command (write) and query (read) responsibilities across services.

**Rationale**:
- **Performance**: Optimized data models for different access patterns
- **Scalability**: Read and write operations can scale independently
- **Flexibility**: Different storage technologies for different use cases
- **Maintainability**: Clear separation of concerns

**Implementation**:
- **Commands**: Order Service handles all write operations
- **Queries**: Analytics Service provides optimized read models for reporting
- **Synchronization**: Events keep read models eventually consistent

### 4. Database Choices

#### PostgreSQL for Order Service

**Rationale**:
- **ACID compliance**: Critical for financial transactions
- **Complex queries**: Support for joins, constraints, and triggers
- **Mature ecosystem**: Excellent Spring Data JPA support
- **Transactional outbox**: Reliable event publishing patterns

#### MongoDB for Analytics Service

**Rationale**:
- **Document storage**: Natural fit for aggregated reporting data
- **Horizontal scaling**: Easy to shard for large datasets
- **Flexible schema**: Accommodates evolving analytics requirements
- **Performance**: Optimized for read-heavy workloads

### 5. Service Communication Patterns

**Synchronous (REST)**:
- Used only for direct user-facing operations
- Order creation, status updates, report queries
- Immediate feedback required

**Asynchronous (Events)**:
- All inter-service communication
- Notifications, analytics updates
- Better resilience and scalability

### 6. Observability and Monitoring

**Decision**: Implement comprehensive observability from the start.

**Components**:
- **Correlation IDs**: Track requests across service boundaries
- **Structured logging**: Consistent log format across services
- **Metrics**: Prometheus-compatible metrics for all services
- **Health checks**: Actuator endpoints for monitoring
- **Distributed tracing**: Ready for tools like Zipkin/Jaeger

## Data Models and Storage

### Order Service (PostgreSQL)

```sql
-- Core order entity
CREATE TABLE orders (
    id UUID PRIMARY KEY,
    customer_id VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    total_amount DECIMAL(19,2) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Order line items
CREATE TABLE order_lines (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id),
    product_id VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price DECIMAL(19,2) NOT NULL
);

-- Transactional outbox
CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    event_type VARCHAR(255) NOT NULL,
    event_data JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL,
    processed_at TIMESTAMP
);

-- Audit trail
CREATE TABLE order_audit (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id),
    previous_status VARCHAR(50),
    new_status VARCHAR(50) NOT NULL,
    reason TEXT,
    created_at TIMESTAMP NOT NULL
);
```

### Analytics Service (MongoDB)

```javascript
// Daily sales aggregation
{
  "_id": ObjectId("..."),
  "date": "2025-09-19",
  "totalOrders": 150,
  "totalRevenue": 15750.50,
  "averageOrderValue": 105.00,
  "topProducts": [
    {"productId": "product-1", "quantity": 45, "revenue": 1347.55},
    {"productId": "product-2", "quantity": 38, "revenue": 1899.62}
  ]
}

// Order status summary
{
  "_id": ObjectId("..."),
  "date": "2025-09-19",
  "statusCounts": {
    "PENDING": 25,
    "PROCESSING": 15,
    "PROCESSED": 85,
    "SHIPPED": 20,
    "CANCELLED": 5
  }
}
```

## Index Strategy

### PostgreSQL Indexes

```sql
-- Performance indexes
CREATE INDEX idx_orders_customer_id ON orders(customer_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_created_at ON orders(created_at);
CREATE INDEX idx_order_lines_order_id ON order_lines(order_id);
CREATE INDEX idx_outbox_events_processed ON outbox_events(processed_at) WHERE processed_at IS NULL;
CREATE INDEX idx_order_audit_order_id ON order_audit(order_id);
```

### MongoDB Indexes

```javascript
// Analytics collection indexes
db.dailySales.createIndex({"date": 1});
db.orderStatusSummary.createIndex({"date": 1});
db.topProducts.createIndex({"date": 1, "productId": 1});
```

## Scalability Considerations

### Horizontal Scaling

**Order Service**:
- Stateless design allows multiple instances
- Database connection pooling for concurrent requests
- Considerations for outbox publisher coordination

**Notification Service**:
- Consumer group partitioning for parallel processing
- Idempotent message handling for retries
- Rate limiting for external service integrations

**Analytics Service**:
- Event processing can be partitioned by date or customer
- MongoDB sharding for large datasets
- Read replicas for report queries

### Vertical Scaling

**Database Optimization**:
- Connection pooling and query optimization
- Partitioning large tables by date
- Archive old data to reduce index size

**JVM Tuning**:
- Garbage collection optimization
- Memory allocation for high-throughput scenarios
- Thread pool sizing for concurrent processing

## Security Considerations

### Authentication and Authorization

**Current State**: Basic setup for development
**Production Requirements**:
- OAuth 2.0 / JWT tokens for API access
- Service-to-service authentication
- Role-based access control (RBAC)

### Data Protection

**Encryption**:
- TLS for all external communication
- Database encryption at rest
- Sensitive data masking in logs

**Audit Trail**:
- Complete order lifecycle tracking
- Event sourcing provides immutable audit log
- Correlation IDs for security incident investigation

## Error Handling and Resilience

### Retry Patterns

**Notification Service**:
```java
@RetryableTopic(
    attempts = "3",
    backoff = @Backoff(delay = 1000, multiplier = 2.0),
    dltStrategy = DltStrategy.FAIL_ON_ERROR
)
public void handleOrderEvent(OrderCreatedEvent event) {
    // Process notification with automatic retries
}
```

**Circuit Breaker**:
- Prevent cascading failures
- Graceful degradation of non-critical features
- Health check integration

### Dead Letter Queues

**Implementation**:
- Failed events sent to DLQ for manual inspection
- Retry mechanisms with exponential backoff
- Monitoring and alerting on DLQ depth

## Performance Characteristics

### Expected Throughput

**Order Service**:
- 1,000 orders/minute baseline
- Sub-200ms response time for order creation
- Database connection pool sized for 50 concurrent connections

**Event Processing**:
- Kafka can handle 10,000+ events/second
- Consumer lag monitoring for performance alerts
- Batch processing for analytics aggregations

### Monitoring Metrics

**Business Metrics**:
- Order creation rate
- Average order value
- Order status distribution
- Processing time percentiles

**Technical Metrics**:
- Database connection utilization
- Kafka consumer lag
- JVM memory and GC metrics
- API response times and error rates

## Future Enhancements

### Short Term

1. **Circuit Breakers**: Implement Hystrix or Resilience4j
2. **Caching**: Redis for frequently accessed data
3. **API Gateway**: Centralized routing and rate limiting
4. **Distributed Tracing**: Zipkin or Jaeger integration

### Medium Term

1. **Event Sourcing**: Full event store implementation
2. **Saga Pattern**: Complex transaction orchestration
3. **GraphQL**: Flexible query interface for frontends
4. **Machine Learning**: Predictive analytics and recommendations

### Long Term

1. **Multi-tenancy**: Support for multiple organizations
2. **Global Distribution**: Cross-region deployment
3. **Kubernetes**: Container orchestration
4. **Microservice Mesh**: Service discovery and communication

## Testing Strategy

### Unit Testing

**Coverage Requirements**: 80% minimum
**Tools**: JUnit 5, Mockito, AssertJ
**Focus**: Business logic, edge cases, error conditions

### Integration Testing

**Testcontainers**: Real databases and Kafka for testing
**Contract Testing**: API compatibility between services
**End-to-End**: Complete user journey validation

### Performance Testing

**Load Testing**: Simulated user traffic with realistic patterns
**Stress Testing**: Determine system breaking points
**Chaos Engineering**: Resilience validation with failure injection

## Deployment Considerations

### Environment Parity

**Development**: Docker Compose for local development
**Staging**: Kubernetes with similar production configuration
**Production**: Managed services (RDS, Kafka, MongoDB Atlas)

### Blue-Green Deployment

**Zero Downtime**: Rolling updates with health checks
**Rollback Strategy**: Quick reversion for failed deployments
**Database Migrations**: Backward-compatible schema changes

### Configuration Management

**Externalized Config**: Environment-specific properties
**Secrets Management**: Encrypted storage for sensitive data
**Feature Flags**: Runtime behavior modification without deployment

This architecture provides a solid foundation for a scalable, maintainable e-commerce order management system while demonstrating modern microservices patterns and best practices.
