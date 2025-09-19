-- Migration to add outbox pattern fields to order_events table and create order_events_dlq table

-- Add new columns to order_events table for Kafka outbox pattern
ALTER TABLE order_events
ADD COLUMN published BOOLEAN NOT NULL DEFAULT FALSE,
ADD COLUMN published_at TIMESTAMP,
ADD COLUMN next_retry_at TIMESTAMP,
ADD COLUMN correlation_id VARCHAR(255),
ADD COLUMN topic_name VARCHAR(100),
ADD COLUMN partition_key VARCHAR(255);

-- Create indexes for outbox pattern queries
CREATE INDEX IF NOT EXISTS idx_order_event_published ON order_events (published);
CREATE INDEX IF NOT EXISTS idx_order_event_unpublished ON order_events (published, processed, next_retry_at);

-- Create order_events_dlq table for failed events
CREATE TABLE order_events_dlq (
    dlq_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_event_id UUID NOT NULL,
    order_id UUID NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    event_data TEXT,
    topic_name VARCHAR(100),
    partition_key VARCHAR(255),
    correlation_id VARCHAR(255),
    final_error_message TEXT,
    retry_count INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_at TIMESTAMP,
    resolved_by VARCHAR(255),
    resolution_notes VARCHAR(1000)
);

-- Create indexes for DLQ table
CREATE INDEX idx_order_event_dlq_original_event_id ON order_events_dlq (original_event_id);
CREATE INDEX idx_order_event_dlq_order_id ON order_events_dlq (order_id);
CREATE INDEX idx_order_event_dlq_created_at ON order_events_dlq (created_at);
CREATE INDEX idx_order_event_dlq_resolved ON order_events_dlq (resolved);

-- Add foreign key constraint for DLQ table
ALTER TABLE order_events_dlq
ADD CONSTRAINT fk_order_events_dlq_order_id
FOREIGN KEY (order_id) REFERENCES orders (order_id);

-- Comment on tables and important columns
COMMENT ON TABLE order_events_dlq IS 'Dead Letter Queue for order events that failed to publish after max retry attempts';
COMMENT ON COLUMN order_events.published IS 'Indicates if the event has been successfully published to Kafka';
COMMENT ON COLUMN order_events.published_at IS 'Timestamp when the event was successfully published to Kafka';
COMMENT ON COLUMN order_events.next_retry_at IS 'Scheduled time for next retry attempt using exponential backoff';
COMMENT ON COLUMN order_events.correlation_id IS 'Correlation ID for tracking events across service boundaries';
COMMENT ON COLUMN order_events.topic_name IS 'Kafka topic name where the event should be published';
COMMENT ON COLUMN order_events.partition_key IS 'Kafka partition key for ensuring ordered processing per order';
