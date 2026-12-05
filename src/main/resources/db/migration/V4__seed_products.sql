-- ==============================================================================
-- Flyway Migration V4: Seed Initial Products
-- ==============================================================================

-- Seed standard brick quality products
INSERT INTO products (product_code, name, description, bricks_per_trolley, active, created_by) VALUES
('QUALITY_1', 'Quality 1 Bricks', 'Premium grade bricks - highest quality', 1500, TRUE, 'SYSTEM'),
('QUALITY_2', 'Quality 2 Bricks', 'Standard grade bricks', 1500, TRUE, 'SYSTEM'),
('QUALITY_3', 'Quality 3 Bricks', 'Economy grade bricks', 1500, TRUE, 'SYSTEM'),
('BROKEN', 'Broken Bricks', 'Damaged or broken bricks', 1500, TRUE, 'SYSTEM');
