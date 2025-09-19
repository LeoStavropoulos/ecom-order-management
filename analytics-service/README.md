# Analytics & Reporting Service

## Overview

The Analytics & Reporting Service is a sophisticated microservice that implements CQRS (Command Query Responsibility Segregation) patterns with MongoDB for fast read operations and comprehensive business intelligence reporting. It consumes order events from Kafka and maintains real-time aggregated metrics for business analytics.

## Architecture

### CQRS Implementation
- **Command Side**: Event consumption from Kafka updates aggregated data
- **Query Side**: Fast read operations from pre-computed aggregates in MongoDB
- **Event-Driven**: Processes OrderCreated and OrderProcessed events asynchronously

### Technology Stack
- **Spring Boot 3.x** - Application framework
- **MongoDB** - Document database for aggregated data storage
- **Spring Kafka** - Event consumption and processing
- **Spring Data MongoDB** - Data access layer with aggregation pipelines
- **TestContainers** - Integration testing with real databases

## Key Features

### Real-Time Analytics
- **Daily Sales Aggregation**: Tracks total revenue and order counts by date
- **Product Sales Tracking**: Monitors product-wise sales performance and trends
- **Order Status Analytics**: Real-time order status distribution tracking

### Advanced Reporting
- **MongoDB Aggregation Pipelines**: Complex analytical queries for business intelligence
- **Top-Selling Products**: Advanced performance scoring with consistency metrics
- **Revenue Trends**: Weekly/monthly revenue growth analysis
- **Performance Metrics**: Product efficiency and profitability analysis

### Production-Ready Features
- **Structured Logging**: Correlation ID tracking across service boundaries
- **Health Monitoring**: Actuator endpoints for service health checks
- **Error Handling**: Comprehensive exception handling with proper HTTP responses
- **Configuration Management**: Environment-specific configurations

## API Endpoints

### Daily Sales Report
```http
GET /reports/daily-sales?from=YYYY-MM-DD&to=YYYY-MM-DD
```
Returns aggregated daily sales data with total revenue and order counts.

### Top Products Report
```http
GET /reports/top-products?from=YYYY-MM-DD&to=YYYY-MM-DD&limit=10
```
Returns top-selling products using advanced MongoDB aggregation with performance scoring.

### Orders by Status
```http
GET /reports/orders-by-status
```
Returns current distribution of orders across different status values.

### Product Performance Trends
```http
GET /reports/product-trends?from=YYYY-MM-DD&to=YYYY-MM-DD
```
Returns detailed product performance analysis with trend metrics.

## Data Models

### Daily Sales Aggregate
```json
{
  "date": "2023-12-01",
  "totalAmount": 1250.00,
  "orderCount": 15
}
```

### Product Sales Aggregate
```json
{
  "productId": "prod-123",
  "date": "2023-12-01",
  "quantitySold": 25,
  "revenue": 750.00
}
```

### Order Status Summary
```json
{
  "status": "CONFIRMED",
  "count": 150
}
```

## MongoDB Aggregation Examples

### Top-Selling Products (Last 7 Days)
The service includes sophisticated aggregation pipelines that demonstrate:
- Date filtering and range queries
- Grouping with multiple aggregation functions
- Computed fields and performance scoring
- Complex sorting and limiting operations

### Sample Aggregation Pipeline
```javascript
[
  // Filter last 7 days
  { $match: { date: { $gte: ISODate("2023-11-24"), $lte: ISODate("2023-12-01") } } },
  
  // Group by product and aggregate metrics
  { $group: {
      _id: "$productId",
      totalQuantitySold: { $sum: "$quantitySold" },
      totalRevenue: { $sum: "$revenue" },
      avgDailyQuantity: { $avg: "$quantitySold" },
      activeDays: { $sum: 1 }
    }
  },
  
  // Add computed performance metrics
  { $addFields: {
      productId: "$_id",
      revenuePerUnit: { $divide: ["$totalRevenue", "$totalQuantitySold"] },
      performanceScore: { $multiply: ["$totalQuantitySold", "$totalRevenue"] }
    }
  },
  
  // Sort by performance score
  { $sort: { performanceScore: -1 } },
  
  // Limit results
  { $limit: 10 }
]
```

## Event Processing

### Kafka Consumer Configuration
- **Group ID**: analytics-service-group
- **Auto Offset Reset**: earliest
- **Manual Acknowledgment**: Ensures reliable processing
- **Concurrency**: 3 concurrent consumers for scalability

### Event Types Processed
1. **OrderCreatedEvent**: Updates daily sales, product sales, and order status aggregates
2. **OrderProcessedEvent**: Updates order status transitions and analytics

## Setup Instructions

### Prerequisites
- Java 11+
- MongoDB 6.0+
- Apache Kafka 2.8+
- Docker (for containerized dependencies)

### Local Development

1. **Start Infrastructure**
```bash
cd infra
docker-compose up -d mongodb kafka
```

2. **Build and Run**
```bash
./gradlew :analytics-service:bootRun
```

3. **Verify Health**
```bash
curl http://localhost:8083/actuator/health
```

### Configuration

#### MongoDB Connection
```yaml
spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/analytics
      database: analytics
```

#### Kafka Consumer
```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: analytics-service-group
      auto-offset-reset: earliest
```

## Testing

### Unit Tests
- Service layer business logic validation
- Repository interaction testing
- Event processing verification

### Integration Tests
- MongoDB integration with TestContainers
- Kafka consumer integration testing
- End-to-end API testing

### Running Tests
```bash
./gradlew :analytics-service:test
```

## Performance Considerations

### MongoDB Optimization
- **Compound Indexes**: Optimized for date-range queries
- **Aggregation Pipelines**: Pre-computed metrics for fast reads
- **Document Design**: Denormalized for query performance

### Kafka Processing
- **Batch Processing**: Efficient event consumption
- **Error Handling**: Dead letter topic pattern for failed events
- **Monitoring**: Comprehensive logging and metrics

## Monitoring & Observability

### Health Checks
- `/actuator/health` - Service health status
- `/actuator/info` - Service information
- `/actuator/metrics` - Performance metrics

### Logging
- Structured JSON logging with correlation IDs
- Event processing tracking
- Performance monitoring

### Metrics
- Event processing rates
- Database query performance
- Error rates and types

## Example Usage

See `curl-examples.md` for detailed API usage examples and sample responses.

## Future Enhancements

- Real-time dashboard integration
- Machine learning-based demand forecasting
- Advanced customer analytics
- Multi-tenant reporting capabilities
