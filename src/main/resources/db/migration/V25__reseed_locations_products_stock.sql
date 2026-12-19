-- ==============================================================================
-- Flyway Migration V25: Re-seed inventory_locations, products, inventory_stock
-- ==============================================================================
-- V21 truncated these tables. This restores the standard kiln locations,
-- brick quality grades (products), and initializes zero stock cross-join.
-- ==============================================================================

-- 1. Re-seed inventory locations (from V6)
INSERT INTO inventory_locations (location_code, name, description, active, created_by) VALUES
('KILN_SIDE', 'Kiln Side', 'Bricks directly from kiln cooling area', TRUE, 'SYSTEM'),
('STOCK_YARD_A', 'Stock Yard A', 'Primary storage yard - north side', TRUE, 'SYSTEM'),
('STOCK_YARD_B', 'Stock Yard B', 'Secondary storage yard - south side', TRUE, 'SYSTEM'),
('DISPATCH_AREA', 'Dispatch Area', 'Ready for dispatch to customers', TRUE, 'SYSTEM')
ON CONFLICT (location_code) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    active = EXCLUDED.active;

-- 2. Re-seed products with quality grades (from V4)
-- Note: V21 left products table with different data. We upsert by product_code.
INSERT INTO products (product_code, name, description, bricks_per_trolley, active, created_by) VALUES
('QUALITY_1', 'Quality 1 Bricks', 'Premium grade bricks - highest quality', 1500, TRUE, 'SYSTEM'),
('QUALITY_2', 'Quality 2 Bricks', 'Standard grade bricks', 1500, TRUE, 'SYSTEM'),
('QUALITY_3', 'Quality 3 Bricks', 'Economy grade bricks', 1500, TRUE, 'SYSTEM'),
('BROKEN', 'Broken Bricks', 'Damaged or broken bricks', 1500, TRUE, 'SYSTEM')
ON CONFLICT (product_code) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    bricks_per_trolley = EXCLUDED.bricks_per_trolley,
    active = EXCLUDED.active;

-- 3. Initialize stock cross-join: zero stock for each active product at each active location
INSERT INTO inventory_stock (product_id, location_id, quantity_bricks, minimum_threshold, created_by)
SELECT p.id, l.id, 0, 5000, 'SYSTEM'
FROM products p
CROSS JOIN inventory_locations l
WHERE p.active = TRUE AND l.active = TRUE
ON CONFLICT (product_id, location_id) DO NOTHING;

-- Verify
SELECT 'Locations:' as check, count(*) FROM inventory_locations WHERE active = TRUE
UNION ALL
SELECT 'Products (quality grades):', count(*) FROM products WHERE active = TRUE AND product_code IN ('QUALITY_1','QUALITY_2','QUALITY_3','BROKEN')
UNION ALL
SELECT 'Inventory stock rows:', count(*) FROM inventory_stock;