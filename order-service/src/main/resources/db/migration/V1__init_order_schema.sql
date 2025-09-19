-- Enhanced Orders table with proper field mapping
CREATE TABLE orders (
    order_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'UNPROCESSED'
        CHECK (status IN ('UNPROCESSED', 'PROCESSING', 'PROCESSED', 'SHIPPED', 'CANCELLED')),
    order_date TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_modified TIMESTAMPTZ NOT NULL DEFAULT now(),
    total_amount NUMERIC(12,2) NOT NULL DEFAULT 0.00,
    notes VARCHAR(500),
    deleted BOOLEAN NOT NULL DEFAULT false,
    version BIGINT NOT NULL DEFAULT 0
);

-- Create indexes for orders table
CREATE INDEX idx_order_customer_id ON orders(customer_id);
CREATE INDEX idx_order_status ON orders(status);
CREATE INDEX idx_order_date ON orders(order_date);

-- Enhanced Order lines table
CREATE TABLE order_lines (
    order_line_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price > 0),
    line_total NUMERIC(12,2) NOT NULL CHECK (line_total > 0),
    created_date TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Create indexes for order_lines table
CREATE INDEX idx_order_line_order_id ON order_lines(order_id);
CREATE INDEX idx_order_line_product_id ON order_lines(product_id);

-- Enhanced Inventory table
CREATE TABLE inventory (
    inventory_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID UNIQUE NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    sku VARCHAR(100) NOT NULL,
    available_quantity INTEGER NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    reserved_quantity INTEGER NOT NULL DEFAULT 0 CHECK (reserved_quantity >= 0),
    minimum_stock_level INTEGER NOT NULL DEFAULT 0 CHECK (minimum_stock_level >= 0),
    unit_cost NUMERIC(10,2) CHECK (unit_cost > 0),
    active BOOLEAN NOT NULL DEFAULT true,
    created_date TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_modified TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0
);

-- Create indexes for inventory table
CREATE UNIQUE INDEX idx_inventory_product_id ON inventory(product_id);

-- Enhanced Order events table (outbox pattern + audit trail)
CREATE TABLE order_events (
    event_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,
    event_type VARCHAR(64) NOT NULL,
    event_date TIMESTAMPTZ NOT NULL DEFAULT now(),
    event_data TEXT,
    description VARCHAR(1000),
    user_id UUID,
    user_name VARCHAR(100),
    processed BOOLEAN NOT NULL DEFAULT false,
    processed_date TIMESTAMPTZ,
    error_message VARCHAR(500),
    retry_count INTEGER NOT NULL DEFAULT 0 CHECK (retry_count >= 0)
);

-- Create indexes for order_events table
CREATE INDEX idx_order_event_order_id ON order_events(order_id);
CREATE INDEX idx_order_event_type ON order_events(event_type);
CREATE INDEX idx_order_event_date ON order_events(event_date);
CREATE INDEX idx_order_event_processed ON order_events(processed);

-- Create trigger to update last_modified timestamp on orders
CREATE OR REPLACE FUNCTION update_last_modified_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.last_modified = now();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_orders_last_modified
    BEFORE UPDATE ON orders
    FOR EACH ROW
    EXECUTE FUNCTION update_last_modified_column();

CREATE TRIGGER update_inventory_last_modified
    BEFORE UPDATE ON inventory
    FOR EACH ROW
    EXECUTE FUNCTION update_last_modified_column();
