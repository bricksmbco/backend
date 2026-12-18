-- Seed demo dispatches for the N+1 comparison (dev DB only)
BEGIN;

-- Give some stock so reservations would pass
UPDATE inventory_stock SET quantity_bricks = 5000 WHERE quantity_bricks = 0;

DELETE FROM dispatch_items;
DELETE FROM dispatches;
SELECT setval('dispatches_id_seq', 1, false);
SELECT setval('dispatch_items_id_seq', 1, false);

-- 25 dispatches, cycling orders 1..4 and statuses
DO $$
DECLARE
    i INT;
    ord INT;
    st TEXT;
    disp_id BIGINT;
    prod INT;
    loc INT;
BEGIN
    FOR i IN 1..25 LOOP
        ord := ((i - 1) % 4) + 1;
        CASE (i % 5)
            WHEN 0 THEN st := 'PLANNED';
            WHEN 1 THEN st := 'LOADING';
            WHEN 2 THEN st := 'DISPATCHED';
            WHEN 3 THEN st := 'DELIVERED';
            ELSE st := 'CANCELLED';
        END CASE;

        -- product/location per order (matching its order item)
        CASE ord
            WHEN 1 THEN prod := 2; loc := 1;
            WHEN 2 THEN prod := 1; loc := 2;
            WHEN 3 THEN prod := 3; loc := 3;
            ELSE prod := 1; loc := 4;
        END CASE;

        INSERT INTO dispatches (dispatch_number, order_id, customer_id, dispatch_date, status, driver_name, loading_location, destination, created_at, updated_at)
        VALUES ('DSP-20261215-' || lpad(i::text, 4, '0'), ord, 1, '2026-12-15', st,
                'Driver ' || i, 'Kiln Side', 'Destination ' || i, now(), now())
        RETURNING id INTO disp_id;

        -- 2 line items per dispatch so collections amplify the N+1
        INSERT INTO dispatch_items (dispatch_id, product_id, quantity_bricks, quantity_trolleys, location_id, created_at, updated_at)
        VALUES (disp_id, prod, 750, 0.5, loc, now(), now());
        INSERT INTO dispatch_items (dispatch_id, product_id, quantity_bricks, quantity_trolleys, location_id, created_at, updated_at)
        VALUES (disp_id, prod, 750, 0.5, loc, now(), now());
    END LOOP;
END $$;

COMMIT;

SELECT count(*) AS dispatches, (SELECT count(*) FROM dispatch_items) AS items FROM dispatches;
