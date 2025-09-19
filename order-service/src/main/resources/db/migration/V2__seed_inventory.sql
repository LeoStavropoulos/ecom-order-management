-- Seed inventory data with enhanced schema fields
INSERT INTO inventory (product_id, product_name, sku, available_quantity, reserved_quantity, minimum_stock_level, unit_cost, active) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Wireless Bluetooth Headphones', 'WBH-001', 100, 0, 10, 29.99, true),
    ('22222222-2222-2222-2222-222222222222', 'USB-C Charging Cable', 'USC-002', 50, 0, 5, 12.99, true),
    ('33333333-3333-3333-3333-333333333333', 'Smartphone Case - Clear', 'SPC-003', 200, 0, 20, 8.99, true),
    ('44444444-4444-4444-4444-444444444444', 'Premium Laptop Stand', 'PLS-004', 10, 0, 2, 89.99, true),
    ('55555555-5555-5555-5555-555555555555', 'Screen Cleaning Kit', 'SCK-005', 500, 0, 50, 4.99, true),
    ('66666666-6666-6666-6666-666666666666', 'Wireless Mouse', 'WM-006', 75, 0, 15, 24.99, true),
    ('77777777-7777-7777-7777-777777777777', 'Mechanical Keyboard', 'MK-007', 30, 0, 5, 129.99, true),
    ('88888888-8888-8888-8888-888888888888', 'External Hard Drive 1TB', 'EHD-008', 25, 0, 3, 79.99, true),
    ('99999999-9999-9999-9999-999999999999', 'Webcam HD 1080p', 'WHD-009', 40, 0, 8, 49.99, true),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Power Bank 10000mAh', 'PB-010', 60, 0, 12, 34.99, true);

