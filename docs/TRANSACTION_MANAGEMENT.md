# Transaction Management Documentation

## Overview
This document outlines the comprehensive transactional semantics implemented across the Order Service to ensure data consistency, especially for the outbox pattern where events must be inserted within the same transaction as business operations.

## Transactional Architecture

### Core Principles
1. **Atomicity**: All business operations and their corresponding outbox events happen within a single transaction
2. **Consistency**: Database state remains consistent even if operations fail
3. **Isolation**: Concurrent operations don't interfere with each other
4. **Durability**: Committed transactions are permanently stored

### Transaction Configuration
- **Transaction Manager**: JPA Transaction Manager with nested transaction support
- **Default Timeout**: 30 seconds for long-running operations
- **Proxy Strategy**: CGLIB proxies for better performance
- **Isolation Level**: READ_COMMITTED for optimal concurrency

## Service-Level Transaction Semantics

### OrderServiceImpl

#### Write Operations (PROPAGATION.REQUIRED)
- `createOrder()`: Single transaction for inventory reservation + order creation + outbox event
- `updateOrder()`: Atomic updates with audit trail
- `softDeleteOrder()`: Inventory cleanup + soft delete + audit event
- `patchStatus()`: Status change + business logic + outbox event

#### Read Operations (READ_ONLY)
- `listOrders()`: Optimized read-only transaction
- `getOrderById()`: Read-only with proper isolation
- `getOrderHistory()`: Read-only audit trail access

### InventoryServiceImpl

#### All Operations (READ_ONLY)
- Optimized for query performance
- Consistent isolation levels
- No write operations (handled by OrderService)

### EventProcessingServiceImpl

#### Event Processing (REQUIRES_NEW)
- Each event processed in separate transaction
- Failure isolation between events
- Separate transactions for success/failure marking

#### Batch Operations (REQUIRED)
- Scheduled processing with proper boundaries
- Cleanup operations in dedicated transactions
- Statistics gathering with read-only transactions

## Outbox Pattern Implementation

### Transaction Guarantees
1. **Order Creation**: Inventory reservation, order persistence, and event creation are atomic
2. **Status Changes**: Business logic, status update, and event creation are atomic
3. **Order Updates**: Modifications and audit events are atomic
4. **Soft Deletes**: Inventory cleanup, deletion, and audit events are atomic

### Event Processing
- Events are processed asynchronously in separate transactions
- Failed events don't affect successful event processing
- Retry mechanism with proper transaction isolation
- Cleanup operations maintain data consistency

## Key Transaction Patterns

### 1. Business Operation + Outbox Event
```java
@Transactional(
    propagation = Propagation.REQUIRED,
    isolation = Isolation.READ_COMMITTED,
    rollbackFor = Exception.class
)
public OrderResponse createOrder(CreateOrderRequest request) {
    // 1. Validate and reserve inventory
    validateAndReserveInventory(request.orderLines());
    
    // 2. Create and persist order
    Order savedOrder = orderRepository.save(order);
    
    // 3. Create outbox event (same transaction)
    createOrderCreatedEvent(savedOrder);
    
    return orderMapper.toResponse(savedOrder);
}
```

### 2. Optimized Read Operations
```java
@Transactional(
    readOnly = true,
    isolation = Isolation.READ_COMMITTED
)
public PageResponse<OrderSummaryResponse> listOrders(OrderFilterRequest filterRequest) {
    // Read-only operation with optimized transaction
    return pageMapper.toPageResponse(orderPage, orders -> content);
}
```

### 3. Isolated Event Processing
```java
@Transactional(
    propagation = Propagation.REQUIRES_NEW,
    isolation = Isolation.READ_COMMITTED,
    rollbackFor = Exception.class
)
public void processEventInTransaction(OrderEvent event) {
    // Process event and mark as completed atomically
    processEvent(event);
    markEventAsProcessed(event);
}
```

## Error Handling and Rollback

### Automatic Rollback
- All write operations are configured with `rollbackFor = Exception.class`
- Business rule violations trigger complete transaction rollback
- Inventory operations are automatically reversed on failure

### Exception Handling
- Domain exceptions preserve transaction boundaries
- Failed outbox events don't affect business operations
- Proper error logging with transaction context

## Performance Optimizations

### Read-Only Transactions
- All query operations use read-only transactions
- Reduced overhead for SELECT operations
- Better connection pool utilization

### Pessimistic Locking
- Inventory operations use pessimistic locks
- Prevents concurrent stock issues
- Ensures data consistency under load

### Nested Transactions
- Event processing uses separate transaction contexts
- Failure isolation between different operations
- Optimal resource utilization

## Monitoring and Observability

### Transaction Logging
- Comprehensive logging of transaction boundaries
- Success/failure tracking with context
- Performance metrics for transaction duration

### Health Checks
- Transaction manager health monitoring
- Connection pool status tracking
- Event processing queue health

## Best Practices Implemented

1. **Transaction Boundaries**: Clear demarcation of transactional operations
2. **Outbox Consistency**: Events always created within business transaction
3. **Isolation Levels**: Appropriate isolation for different operation types
4. **Error Recovery**: Proper rollback and retry mechanisms
5. **Performance**: Optimized for high-throughput scenarios
6. **Monitoring**: Comprehensive observability for production environments
