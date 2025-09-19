# Analytics Service API Examples

This document provides comprehensive examples of how to interact with the Analytics & Reporting Service APIs.

## Prerequisites

Ensure the analytics service is running on `http://localhost:8083` and that sample data has been processed.

## API Endpoints with Examples

### 1. Daily Sales Report

#### Basic Request
```bash
curl -X GET "http://localhost:8083/reports/daily-sales?from=2023-12-01&to=2023-12-31" \
  -H "Accept: application/json"
```

#### Sample Response
```json
[
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c0",
    "date": "2023-12-01",
    "totalAmount": 1250.50,
    "orderCount": 15
  },
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c1",
    "date": "2023-12-02",
    "totalAmount": 2100.75,
    "orderCount": 23
  },
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c2",
    "date": "2023-12-03",
    "totalAmount": 1875.25,
    "orderCount": 19
  }
]
```

#### Weekly Report (Last 7 Days)
```bash
curl -X GET "http://localhost:8083/reports/daily-sales?from=$(date -d '7 days ago' +%Y-%m-%d)&to=$(date +%Y-%m-%d)" \
  -H "Accept: application/json"
```

### 2. Top Products Report

#### Basic Top 10 Products
```bash
curl -X GET "http://localhost:8083/reports/top-products?from=2023-12-01&to=2023-12-31&limit=10" \
  -H "Accept: application/json"
```

#### Sample Response
```json
[
  {
    "productId": "LAPTOP-DELL-XPS13",
    "totalQuantity": 45,
    "totalRevenue": 67500.00,
    "salesDays": 15,
    "averageDailyQuantity": 3.0,
    "performanceScore": 3037500.00
  },
  {
    "productId": "SMARTPHONE-IPHONE15",
    "totalQuantity": 78,
    "totalRevenue": 85800.00,
    "salesDays": 20,
    "averageDailyQuantity": 3.9,
    "performanceScore": 6692400.00
  },
  {
    "productId": "HEADPHONES-SONY-WH1000XM5",
    "totalQuantity": 92,
    "totalRevenue": 32200.00,
    "salesDays": 18,
    "averageDailyQuantity": 5.1,
    "performanceScore": 2962400.00
  }
]
```

#### Top 5 Products for Specific Week
```bash
curl -X GET "http://localhost:8083/reports/top-products?from=2023-12-01&to=2023-12-07&limit=5" \
  -H "Accept: application/json"
```

### 3. Orders by Status Report

#### Current Status Distribution
```bash
curl -X GET "http://localhost:8083/reports/orders-by-status" \
  -H "Accept: application/json"
```

#### Sample Response
```json
[
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c3",
    "status": "PENDING",
    "count": 25
  },
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c4",
    "status": "CONFIRMED",
    "count": 150
  },
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c5",
    "status": "SHIPPED",
    "count": 89
  },
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c6",
    "status": "DELIVERED",
    "count": 234
  },
  {
    "id": "6566a1b2c8f4d5e6f7a8b9c7",
    "status": "CANCELLED",
    "count": 12
  }
]
```

### 4. Product Performance Trends

#### Advanced Product Analytics
```bash
curl -X GET "http://localhost:8083/reports/product-trends?from=2023-11-01&to=2023-12-31" \
  -H "Accept: application/json"
```

#### Sample Response
```json
[
  {
    "productId": "LAPTOP-DELL-XPS13",
    "totalQuantity": 45,
    "totalRevenue": 67500.00,
    "salesDays": 15,
    "averageDailyQuantity": 3.0,
    "performanceScore": 3037500.00,
    "firstSaleDate": "2023-11-15",
    "lastSaleDate": "2023-12-28"
  }
]
```

## Error Handling Examples

### 1. Invalid Date Range
```bash
curl -X GET "http://localhost:8083/reports/daily-sales?from=2023-12-31&to=2023-12-01" \
  -H "Accept: application/json"
```

#### Error Response
```json
{
  "timestamp": "2023-12-15T10:30:00",
  "message": "From date cannot be after to date",
  "details": "uri=/reports/daily-sales",
  "status": 400
}
```

### 2. Invalid Date Format
```bash
curl -X GET "http://localhost:8083/reports/daily-sales?from=invalid-date&to=2023-12-31" \
  -H "Accept: application/json"
```

#### Error Response
```json
{
  "timestamp": "2023-12-15T10:30:00",
  "message": "Invalid date format. Use YYYY-MM-DD",
  "details": "uri=/reports/daily-sales",
  "status": 400
}
```

### 3. Invalid Limit Parameter
```bash
curl -X GET "http://localhost:8083/reports/top-products?from=2023-12-01&to=2023-12-31&limit=150" \
  -H "Accept: application/json"
```

#### Error Response
```json
{
  "timestamp": "2023-12-15T10:30:00",
  "message": "Limit must be between 1 and 100",
  "details": "uri=/reports/top-products",
  "status": 400
}
```

## Health Check Examples

### Service Health
```bash
curl -X GET "http://localhost:8083/actuator/health" \
  -H "Accept: application/json"
```

#### Sample Response
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "MongoDB",
        "version": "6.0.0"
      }
    },
    "kafka": {
      "status": "UP",
      "details": {
        "clusterId": "kafka-cluster-1"
      }
    }
  }
}
```

### Service Information
```bash
curl -X GET "http://localhost:8083/actuator/info" \
  -H "Accept: application/json"
```

#### Sample Response
```json
{
  "app": {
    "name": "analytics-service",
    "version": "1.0.0",
    "description": "Analytics and Reporting Service for E-commerce Order Management"
  },
  "build": {
    "time": "2023-12-15T08:00:00Z",
    "version": "1.0.0"
  }
}
```

## Advanced Usage Examples

### 1. Monthly Revenue Report Script
```bash
#!/bin/bash
# Get monthly revenue for the current year

YEAR=$(date +%Y)
for month in {01..12}; do
  from_date="${YEAR}-${month}-01"
  to_date="${YEAR}-${month}-$(date -d "${from_date} + 1 month - 1 day" +%d)"
  
  echo "Month ${month}:"
  curl -s "http://localhost:8083/reports/daily-sales?from=${from_date}&to=${to_date}" | \
    jq '.[] | .totalAmount' | \
    awk '{sum += $1} END {print "Total Revenue: $" sum}'
  echo ""
done
```

### 2. Product Performance Comparison
```bash
#!/bin/bash
# Compare product performance across different time periods

# Last month
LAST_MONTH_START=$(date -d "last month" +%Y-%m-01)
LAST_MONTH_END=$(date -d "last month" +%Y-%m-31)

# This month
THIS_MONTH_START=$(date +%Y-%m-01)
THIS_MONTH_END=$(date +%Y-%m-31)

echo "Top products last month:"
curl -s "http://localhost:8083/reports/top-products?from=${LAST_MONTH_START}&to=${LAST_MONTH_END}&limit=5" | \
  jq '.[] | "\(.productId): \(.totalQuantity) units, $\(.totalRevenue)"'

echo ""
echo "Top products this month:"
curl -s "http://localhost:8083/reports/top-products?from=${THIS_MONTH_START}&to=${THIS_MONTH_END}&limit=5" | \
  jq '.[] | "\(.productId): \(.totalQuantity) units, $\(.totalRevenue)"'
```

### 3. Order Status Monitoring
```bash
#!/bin/bash
# Monitor order status distribution and alert on anomalies

response=$(curl -s "http://localhost:8083/reports/orders-by-status")
pending_count=$(echo $response | jq '.[] | select(.status=="PENDING") | .count')
total_orders=$(echo $response | jq '[.[] | .count] | add')

pending_percentage=$(echo "scale=2; $pending_count * 100 / $total_orders" | bc)

echo "Pending orders: $pending_count ($pending_percentage%)"

if (( $(echo "$pending_percentage > 20" | bc -l) )); then
  echo "WARNING: High percentage of pending orders detected!"
fi
```

## Integration with Business Intelligence Tools

### Power BI / Tableau Connection
The analytics service can be integrated with BI tools using REST API connectors:

1. **Data Source Configuration**:
   - Base URL: `http://localhost:8083/reports`
   - Authentication: Bearer token (if implemented)
   - Refresh frequency: Every 15 minutes

2. **Sample Power Query (Power BI)**:
```powerquery
let
    Source = Json.Document(Web.Contents("http://localhost:8083/reports/daily-sales?from=2023-01-01&to=2023-12-31")),
    #"Converted to Table" = Table.FromList(Source, Splitter.SplitByNothing(), null, null, ExtraValues.Error),
    #"Expanded Column1" = Table.ExpandRecordColumn(#"Converted to Table", "Column1", {"date", "totalAmount", "orderCount"}, {"Date", "Revenue", "Orders"})
in
    #"Expanded Column1"
```

## Performance Testing Examples

### Load Testing with curl
```bash
#!/bin/bash
# Simple load test for the analytics endpoints

for i in {1..100}; do
  curl -s "http://localhost:8083/reports/daily-sales?from=2023-12-01&to=2023-12-31" > /dev/null &
done
wait
echo "Completed 100 concurrent requests"
```

### Response Time Monitoring
```bash
#!/bin/bash
# Monitor API response times

endpoint="http://localhost:8083/reports/top-products?from=2023-12-01&to=2023-12-31&limit=10"

for i in {1..10}; do
  start_time=$(date +%s%N)
  curl -s "$endpoint" > /dev/null
  end_time=$(date +%s%N)
  
  duration=$(( (end_time - start_time) / 1000000 ))
  echo "Request $i: ${duration}ms"
done
```
