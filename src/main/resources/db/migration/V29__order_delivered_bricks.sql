-- Multi-trip delivery support: track how many bricks of each order have been DELIVERED.
-- An order completes only when delivered bricks >= ordered bricks, not on the first trip.
ALTER TABLE sales_orders
    ADD COLUMN IF NOT EXISTS ordered_bricks   BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS delivered_bricks BIGINT NOT NULL DEFAULT 0;

-- Backfill ordered_bricks from existing order items
UPDATE sales_orders so
SET ordered_bricks = COALESCE(s.ordered, 0)
FROM (
    SELECT o.id, SUM(COALESCE(i.quantity_bricks, 0)) AS ordered
    FROM sales_order_items i
    JOIN sales_orders o ON o.id = i.order_id
    GROUP BY o.id
) s
WHERE so.id = s.id;

-- Backfill delivered_bricks from DELIVERED dispatches only (cancelled ones never count)
UPDATE sales_orders so
SET delivered_bricks = COALESCE(d.delivered, 0)
FROM (
    SELECT o.id, COALESCE(SUM(di.quantity_bricks), 0) AS delivered
    FROM dispatches dp
    JOIN sales_orders o ON o.id = dp.order_id
    LEFT JOIN dispatch_items di ON di.dispatch_id = dp.id
    WHERE dp.status = 'DELIVERED'
    GROUP BY o.id
) d
WHERE so.id = d.id;

-- Orders that are fully delivered are complete (unless already terminal)
UPDATE sales_orders
SET status = 'COMPLETED'
WHERE status = 'DISPATCHED'
  AND ordered_bricks > 0
  AND delivered_bricks >= ordered_bricks;
