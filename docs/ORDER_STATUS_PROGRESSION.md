# Order Status Progression Scheduler Documentation

## Overview
The Order Status Progression Scheduler automatically advances orders through their lifecycle stages based on configurable time intervals. This simulates a real-world order fulfillment process where orders progress from creation to shipment without manual intervention.

## Architecture

### Components
1. **OrderStatusProgressionService** - Core service handling automatic progression logic
2. **OrderStatusProgressionProperties** - Configuration properties mapping from application.yml
3. **OrderStatusProgressionController** - Management endpoints for monitoring and control
4. **Scheduler** - Spring @Scheduled method running at configurable intervals

## Configuration

### Application Properties (application.yml)
```yaml
order:
  status-progression:
    enabled: true                        # Enable/disable automatic progression
    check-interval: 30000               # Check interval in milliseconds (30 seconds)
    max-order-age-hours: 24             # Don't process orders older than 24 hours
    batch-size: 50                      # Maximum orders to process per cycle
    delays:
      unprocessed-to-processing: 2      # Minutes to wait before PROCESSING
      processing-to-processed: 5        # Minutes to wait before PROCESSED
      processed-to-shipped: 10          # Minutes to wait before SHIPPED
```

### Environment-Specific Configuration
- **Development**: Short delays (2-5-10 minutes) for quick testing
- **Staging**: Medium delays (30-60-120 minutes) for realistic simulation
- **Production**: Actual business delays (hours/days) based on fulfillment process

## Status Progression Flow

### Automatic Progression Sequence
```
UNPROCESSED ---(2 min)---> PROCESSING ---(5 min)---> PROCESSED ---(10 min)---> SHIPPED
```

### Business Logic per Transition

#### 1. UNPROCESSED → PROCESSING
- **Validation**: Inventory availability check before progression
- **Action**: Reserve stock if not already reserved
- **Failure**: Order remains UNPROCESSED, logs warning
- **Event**: Creates `OrderStatusChanged` event with reason

#### 2. PROCESSING → PROCESSED  
- **Action**: Confirms inventory sale (moves from reserved to sold)
- **Business Logic**: Simulates order fulfillment completion
- **Event**: Creates `OrderStatusChanged` event

#### 3. PROCESSED → SHIPPED
- **Action**: Marks order as shipped (final state)
- **Business Logic**: Simulates shipping process completion
- **Event**: Creates `OrderStatusChanged` event
- **Notification**: Logs shipping confirmation

## Scheduler Implementation

### Scheduling Details
- **Trigger**: `@Scheduled(fixedDelayString = "#{@orderStatusProgressionProperties.checkInterval}")`
- **Execution**: Fixed delay between completion of one run and start of next
- **Transaction**: Each progression cycle runs in its own transaction
- **Error Handling**: Individual order failures don't affect batch processing

### Processing Algorithm
```java
@Scheduled(fixedDelay = configurable)
public void processStatusProgression() {
    1. Find orders eligible for UNPROCESSED → PROCESSING
    2. Validate inventory for each order
    3. Progress eligible orders with proper events
    
    4. Find orders eligible for PROCESSING → PROCESSED
    5. Progress orders and confirm inventory sales
    
    6. Find orders eligible for PROCESSED → SHIPPED
    7. Progress orders to final shipped state
}
```

## Inventory Integration

### Stock Validation
- Before progressing UNPROCESSED orders, validates inventory availability
- Uses existing inventory service methods for consistency
- Prevents progression of orders that cannot be fulfilled

### Inventory State Management
- **PROCESSING**: Inventory remains reserved
- **PROCESSED**: Moves inventory from reserved to sold
- **SHIPPED**: No additional inventory changes

## Monitoring and Management

### REST Endpoints
- `GET /api/v1/management/status-progression/config` - View configuration
- `GET /api/v1/management/status-progression/stats` - View statistics
- `POST /api/v1/management/status-progression/trigger` - Manual trigger
- `POST /api/v1/management/status-progression/orders/{id}/progress` - Progress specific order
- `GET /api/v1/management/status-progression/health` - Health check

### Actuator Endpoint
- `GET /actuator/order-status-progression` - Complete status and stats
- `POST /actuator/order-status-progression` - Trigger progression

### Statistics Tracking
```java
record StatusProgressionStats(
    long totalProcessed,
    long unprocessedToProcessing,
    long processingToProcessed, 
    long processedToShipped,
    long errors
)
```

## Error Handling

### Individual Order Failures
- Logged with order ID and error details
- Increment error counter for monitoring
- Continue processing remaining orders in batch

### Inventory Validation Failures
- Orders remain in current status
- Warning logged for manual investigation
- Could trigger alerts or notifications

### Service-Level Failures
- Entire batch rolled back
- Error counter incremented
- Next scheduled cycle will retry

## Performance Considerations

### Batch Processing
- Configurable batch size prevents overwhelming the system
- Orders processed in memory before database updates
- Efficient queries using existing repository methods

### Transaction Management
- Each progression cycle in single transaction
- Individual order progression uses existing service methods
- Proper isolation levels for concurrent access

### Resource Usage
- Dedicated thread pool executor for status progression
- Configurable intervals prevent resource exhaustion
- Monitoring endpoints for observability

## Operational Features

### Enable/Disable Control
- `order.status-progression.enabled=false` disables all automatic progression
- Service won't start if disabled
- Can be toggled without restart using configuration management

### Manual Override
- Individual orders can be manually progressed via API
- Manual progression bypasses time delays
- Maintains same business logic and event creation

### Age Limits
- Orders older than `max-order-age-hours` are skipped
- Prevents processing of stale or abandoned orders
- Configurable based on business requirements

## Integration Points

### Event System
- All status changes create proper outbox events
- Events processed by existing EventProcessingService
- Maintains audit trail and external system integration

### Business Rules
- Uses existing OrderService.patchStatus() for consistency
- Respects all business validation rules
- Maintains transaction boundaries and error handling

### Inventory System
- Integrates with existing inventory validation
- Uses pessimistic locking for consistency
- Proper stock state management

## Best Practices

### Configuration
- Set realistic delays based on business processes
- Use shorter intervals in development for testing
- Monitor error rates and adjust batch sizes accordingly

### Monitoring
- Set up alerts on error counter increases
- Monitor progression statistics for business insights
- Use health endpoints for service monitoring

### Maintenance
- Regularly review progression statistics
- Adjust delays based on operational feedback
- Monitor inventory validation failure rates
