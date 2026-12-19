-- ==============================================================================
-- Flyway Migration V28: Backfill stock reservations for existing dispatches
-- ==============================================================================
-- Dispatches created before the "plan = reserve" change only VALIDATED stock at
-- plan time; nothing was deducted until DISPATCHED. The new code treats a
-- PLANNED dispatch as a reservation (deducted at plan, restored on cancel/delete).
-- To keep the ledger consistent on upgrade, deduct the total of all PLANNED and
-- LOADING dispatch items from the matching stock rows now.
--
-- DISPATCHED/DELIVERED dispatches already had their stock deducted at
-- DISPATCHED under the old code, so they are excluded (deducting again would
-- double-count).
--
-- Stock is clamped at 0: if a stock row was already manually reduced below the
-- reserved amount, do not drive it negative.
-- ==============================================================================

DO $$
DECLARE
    rec RECORD;
    new_qty BIGINT;
BEGIN
    FOR rec IN
        SELECT s.id             AS stock_id,
               s.quantity_bricks AS current_qty,
               COALESCE(SUM(di.quantity_bricks), 0) AS reserved
        FROM dispatch_items di
        JOIN dispatches d
          ON d.id = di.dispatch_id
         AND d.status IN ('PLANNED', 'LOADING')
        JOIN inventory_stock s
          ON s.product_id = di.product_id
         AND s.location_id = di.location_id
        GROUP BY s.id, s.quantity_bricks
        HAVING COALESCE(SUM(di.quantity_bricks), 0) > 0
    LOOP
        new_qty := GREATEST(rec.current_qty - rec.reserved, 0);
        -- Re-check the quantity at write time so a concurrent transaction that
        -- changed the row in the meantime is not silently clobbered.
        UPDATE inventory_stock
        SET quantity_bricks = new_qty
        WHERE id = rec.stock_id
          AND quantity_bricks = rec.current_qty;

        RAISE NOTICE 'Dispatch reservation backfill: stock % now % (reserved %)', rec.stock_id, new_qty, rec.reserved;
    END LOOP;
END $$;
