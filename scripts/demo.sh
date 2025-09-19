#!/bin/bash

# E-Commerce Order Management System Demo Script
# This script demonstrates the complete event flow from order creation to analytics reporting

set -e  # Exit on any error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Configuration
ORDER_SERVICE_URL="http://localhost:8082"
NOTIFICATION_SERVICE_URL="http://localhost:8083"
ANALYTICS_SERVICE_URL="http://localhost:8081"

# Helper functions
print_header() {
    echo -e "\n${BLUE}========================================${NC}"
    echo -e "${BLUE} $1 ${NC}"
    echo -e "${BLUE}========================================${NC}\n"
}

print_step() {
    echo -e "${YELLOW}➤ $1${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

check_service() {
    local service_name=$1
    local service_url=$2

    print_step "Checking $service_name health..."

    if curl -s -f "$service_url/actuator/health" > /dev/null; then
        print_success "$service_name is running"
        return 0
    else
        print_error "$service_name is not responding"
        return 1
    fi
}

wait_for_processing() {
    print_step "Waiting for event processing..."
    sleep 3
}

# Main demo script
main() {
    print_header "E-Commerce Order Management System Demo"

    echo "This demo will:"
    echo "1. Verify all services are running"
    echo "2. Create sample orders"
    echo "3. Update order statuses"
    echo "4. Show notification logs"
    echo "5. Display analytics reports"
    echo ""

    # Step 1: Health checks
    print_header "Step 1: Service Health Checks"

    if ! check_service "Order Service" "$ORDER_SERVICE_URL"; then
        print_error "Please start the Order Service on port 8082"
        exit 1
    fi

    if ! check_service "Notification Service" "$NOTIFICATION_SERVICE_URL"; then
        print_error "Please start the Notification Service on port 8083"
        exit 1
    fi

    if ! check_service "Analytics Service" "$ANALYTICS_SERVICE_URL"; then
        print_error "Please start the Analytics Service on port 8081"
        exit 1
    fi

    print_success "All services are healthy!"

    # Step 2: Create sample orders
    print_header "Step 2: Creating Sample Orders"

    # Order 1: Electronics
    print_step "Creating Order 1 (Electronics)..."
    ORDER1_RESPONSE=$(curl -s -X POST "$ORDER_SERVICE_URL/api/v1/orders" \
        -H "Content-Type: application/json" \
        -d '{
            "customerId": "customer-001",
            "orderLines": [
                {
                    "productId": "laptop-pro-15",
                    "quantity": 1,
                    "unitPrice": 1299.99
                },
                {
                    "productId": "wireless-mouse",
                    "quantity": 2,
                    "unitPrice": 29.99
                }
            ]
        }')

    ORDER1_ID=$(echo "$ORDER1_RESPONSE" | grep -o '"id":"[^"]*"' | cut -d'"' -f4)
    print_success "Order 1 created with ID: $ORDER1_ID"
    echo "Response: $ORDER1_RESPONSE"
    echo ""

    wait_for_processing

    # Order 2: Clothing
    print_step "Creating Order 2 (Clothing)..."
    ORDER2_RESPONSE=$(curl -s -X POST "$ORDER_SERVICE_URL/api/v1/orders" \
        -H "Content-Type: application/json" \
        -d '{
            "customerId": "customer-002",
            "orderLines": [
                {
                    "productId": "designer-jeans",
                    "quantity": 1,
                    "unitPrice": 89.99
                },
                {
                    "productId": "cotton-tshirt",
                    "quantity": 3,
                    "unitPrice": 19.99
                }
            ]
        }')

    ORDER2_ID=$(echo "$ORDER2_RESPONSE" | grep -o '"id":"[^"]*"' | cut -d'"' -f4)
    print_success "Order 2 created with ID: $ORDER2_ID"
    echo "Response: $ORDER2_RESPONSE"
    echo ""

    wait_for_processing

    # Order 3: Home & Garden
    print_step "Creating Order 3 (Home & Garden)..."
    ORDER3_RESPONSE=$(curl -s -X POST "$ORDER_SERVICE_URL/api/v1/orders" \
        -H "Content-Type: application/json" \
        -d '{
            "customerId": "customer-003",
            "orderLines": [
                {
                    "productId": "coffee-maker",
                    "quantity": 1,
                    "unitPrice": 149.99
                },
                {
                    "productId": "ceramic-mug-set",
                    "quantity": 1,
                    "unitPrice": 39.99
                }
            ]
        }')

    ORDER3_ID=$(echo "$ORDER3_RESPONSE" | grep -o '"id":"[^"]*"' | cut -d'"' -f4)
    print_success "Order 3 created with ID: $ORDER3_ID"
    echo "Response: $ORDER3_RESPONSE"
    echo ""

    wait_for_processing

    # Step 3: Update order statuses
    print_header "Step 3: Order Status Progression"

    if [ -n "$ORDER1_ID" ]; then
        print_step "Updating Order 1 to PROCESSING..."
        UPDATE_RESPONSE=$(curl -s -X PATCH "$ORDER_SERVICE_URL/api/v1/orders/$ORDER1_ID/status" \
            -H "Content-Type: application/json" \
            -d '{
                "status": "PROCESSING",
                "reason": "Payment confirmed, preparing for shipment"
            }')
        print_success "Order 1 status updated"
        echo "Response: $UPDATE_RESPONSE"
        echo ""

        wait_for_processing

        print_step "Updating Order 1 to PROCESSED..."
        curl -s -X PATCH "$ORDER_SERVICE_URL/api/v1/orders/$ORDER1_ID/status" \
            -H "Content-Type: application/json" \
            -d '{
                "status": "PROCESSED",
                "reason": "Order packed and ready for shipping"
            }' > /dev/null
        print_success "Order 1 marked as PROCESSED"

        wait_for_processing
    fi

    if [ -n "$ORDER2_ID" ]; then
        print_step "Updating Order 2 to PROCESSING..."
        curl -s -X PATCH "$ORDER_SERVICE_URL/api/v1/orders/$ORDER2_ID/status" \
            -H "Content-Type: application/json" \
            -d '{
                "status": "PROCESSING",
                "reason": "Inventory allocated"
            }' > /dev/null
        print_success "Order 2 status updated to PROCESSING"

        wait_for_processing
    fi

    # Step 4: Show order details
    print_header "Step 4: Order Details"

    if [ -n "$ORDER1_ID" ]; then
        print_step "Fetching Order 1 details..."
        ORDER1_DETAILS=$(curl -s "$ORDER_SERVICE_URL/api/v1/orders/$ORDER1_ID")
        echo "Order 1 Details:"
        echo "$ORDER1_DETAILS" | python3 -m json.tool 2>/dev/null || echo "$ORDER1_DETAILS"
        echo ""
    fi

    if [ -n "$ORDER2_ID" ]; then
        print_step "Fetching Order 2 details..."
        ORDER2_DETAILS=$(curl -s "$ORDER_SERVICE_URL/api/v1/orders/$ORDER2_ID")
        echo "Order 2 Details:"
        echo "$ORDER2_DETAILS" | python3 -m json.tool 2>/dev/null || echo "$ORDER2_DETAILS"
        echo ""
    fi

    # Step 5: Check notifications
    print_header "Step 5: Notification Logs"

    print_step "Checking recent notifications..."
    NOTIFICATIONS=$(curl -s "$NOTIFICATION_SERVICE_URL/api/v1/notifications/recent" 2>/dev/null || echo "[]")

    if [ "$NOTIFICATIONS" != "[]" ] && [ -n "$NOTIFICATIONS" ]; then
        echo "Recent Notifications:"
        echo "$NOTIFICATIONS" | python3 -m json.tool 2>/dev/null || echo "$NOTIFICATIONS"
    else
        print_step "Checking notification service logs..."
        echo "No notifications endpoint available. Checking log files..."

        # Try to find notification log files
        if [ -f "notification-service/logs/notification-service.log" ]; then
            echo "Latest notification log entries:"
            tail -n 20 notification-service/logs/notification-service.log | grep -E "(OrderCreated|OrderStatus|notification)" || echo "No recent notification logs found"
        else
            echo "Notification logs not found in expected location"
        fi
    fi
    echo ""

    # Step 6: Analytics reports
    print_header "Step 6: Analytics Reports"

    # Get current date for reports
    CURRENT_DATE=$(date +%Y-%m-%d)
    FROM_DATE=$(date -d "30 days ago" +%Y-%m-%d 2>/dev/null || date -v-30d +%Y-%m-%d 2>/dev/null || echo "2025-09-01")

    print_step "Fetching daily sales report..."
    DAILY_SALES=$(curl -s "$ANALYTICS_SERVICE_URL/reports/daily-sales?from=$FROM_DATE&to=$CURRENT_DATE" 2>/dev/null)

    if [ -n "$DAILY_SALES" ] && [ "$DAILY_SALES" != "[]" ]; then
        echo "Daily Sales Report (Last 30 days):"
        echo "$DAILY_SALES" | python3 -m json.tool 2>/dev/null || echo "$DAILY_SALES"
    else
        echo "No daily sales data available yet (events may still be processing)"
    fi
    echo ""

    print_step "Fetching order status summary..."
    ORDER_STATUS_SUMMARY=$(curl -s "$ANALYTICS_SERVICE_URL/reports/order-status-summary" 2>/dev/null)

    if [ -n "$ORDER_STATUS_SUMMARY" ] && [ "$ORDER_STATUS_SUMMARY" != "[]" ]; then
        echo "Order Status Summary:"
        echo "$ORDER_STATUS_SUMMARY" | python3 -m json.tool 2>/dev/null || echo "$ORDER_STATUS_SUMMARY"
    else
        echo "No order status summary available yet (events may still be processing)"
    fi
    echo ""

    print_step "Fetching top products report..."
    TOP_PRODUCTS=$(curl -s "$ANALYTICS_SERVICE_URL/reports/top-products?limit=10" 2>/dev/null)

    if [ -n "$TOP_PRODUCTS" ] && [ "$TOP_PRODUCTS" != "[]" ]; then
        echo "Top Products Report:"
        echo "$TOP_PRODUCTS" | python3 -m json.tool 2>/dev/null || echo "$TOP_PRODUCTS"
    else
        echo "No top products data available yet (events may still be processing)"
    fi
    echo ""

    # Step 7: Show system metrics
    print_header "Step 7: System Metrics"

    print_step "Order Service metrics sample..."
    ORDER_METRICS=$(curl -s "$ORDER_SERVICE_URL/actuator/metrics/http.server.requests" 2>/dev/null)
    if [ -n "$ORDER_METRICS" ]; then
        echo "HTTP Request Metrics:"
        echo "$ORDER_METRICS" | python3 -m json.tool 2>/dev/null || echo "$ORDER_METRICS"
    fi
    echo ""

    # Step 8: Summary
    print_header "Demo Summary"

    echo "✅ Successfully demonstrated the complete e-commerce order management flow:"
    echo ""
    echo "📝 Orders Created:"
    [ -n "$ORDER1_ID" ] && echo "   • Order 1 (Electronics): $ORDER1_ID"
    [ -n "$ORDER2_ID" ] && echo "   • Order 2 (Clothing): $ORDER2_ID"
    [ -n "$ORDER3_ID" ] && echo "   • Order 3 (Home & Garden): $ORDER3_ID"
    echo ""
    echo "🔄 Event Flow Demonstrated:"
    echo "   • Order creation triggers OrderCreatedEvent"
    echo "   • Notification service processes events for customer notifications"
    echo "   • Analytics service aggregates data for reporting"
    echo "   • Status updates trigger OrderStatusChangedEvent"
    echo ""
    echo "📊 Reports Generated:"
    echo "   • Daily sales aggregation"
    echo "   • Order status distribution"
    echo "   • Top products analysis"
    echo ""
    echo "🔍 Observability:"
    echo "   • Health checks for all services"
    echo "   • Metrics collection and monitoring"
    echo "   • Correlation ID tracking across services"
    echo ""
    echo "🚀 Next Steps:"
    echo "   • Explore Swagger UI at http://localhost:8082/swagger-ui.html"
    echo "   • Monitor metrics at http://localhost:8082/actuator/prometheus"
    echo "   • Check application logs for detailed event processing"
    echo "   • Try creating more orders and observe real-time event processing"
    echo ""

    print_success "Demo completed successfully!"
}

# Handle script interruption
trap 'echo -e "\n${RED}Demo interrupted${NC}"; exit 1' INT

# Check if services are accessible before starting
print_step "Checking if services are accessible..."

# Run the main demo
main
