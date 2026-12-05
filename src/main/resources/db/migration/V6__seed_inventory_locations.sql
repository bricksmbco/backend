-- ==============================================================================
-- Flyway Migration V6: Seed Inventory Locations and Initialize Stock
-- ==============================================================================

-- Seed standard inventory yard locations
INSERT INTO inventory_locations (location_code, name, description, active, created_by) VALUES
('KILN_SIDE', 'Kiln Side', 'Bricks directly from kiln cooling area', TRUE, 'SYSTEM'),
('STOCK_YARD_A', 'Stock Yard A', 'Primary storage yard - north side', TRUE, 'SYSTEM'),
('STOCK_YARD_B', 'Stock Yard B', 'Secondary storage yard - south side', TRUE, 'SYSTEM'),
('DISPATCH_AREA', 'Dispatch Area', 'Ready for dispatch to customers', TRUE, 'SYSTEM');

-- Initialize stock for all products (quality grades) across all active locations
-- Default: zero initial stock with 5000 brick minimum threshold per product per location
INSERT INTO inventory_stock (product_id, location_id, quantity_bricks, minimum_threshold, created_by)
SELECT p.id, l.id, 0, 5000, 'SYSTEM'
FROM products p
CROSS JOIN inventory_locations l
WHERE p.active = TRUE AND l.active = TRUE;
