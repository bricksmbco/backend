-- ==============================================================================
-- Flyway Migration V21: Truncate All Tables Except Auth/Role/Entitlement Tables
-- ==============================================================================
-- This migration truncates all business data tables while preserving:
-- - employees (needed for user accounts)
-- - employee_skills (linked to employees)
-- - roles
-- - entitlements
-- - role_entitlements
-- - user_accounts
-- - user_account_roles
-- Run this to clear test data while keeping authentication setup intact.
-- Uses SET session_replication_role = 'replica' to temporarily disable FK checks.
-- Uses dynamic SQL to only truncate tables that exist.
-- Re-initializes coal_stock with a default record since it's a singleton table.
-- ==============================================================================

-- Disable FK checks temporarily (PostgreSQL specific)
SET session_replication_role = 'replica';

-- Truncate tables that exist using dynamic SQL (PostgreSQL doesn't support TRUNCATE IF EXISTS)
DO $$
DECLARE
    business_tables TEXT[] := ARRAY[
        'dispatch_items',
        'dispatches',
        'sales_order_items',
        'sales_orders',
        'payments',
        'production_outputs',
        'production_stage_transitions',
        'production_batches',
        'inventory_transactions',
        'inventory_stock',
        'inventory_locations',
        'product_prices',
        'products',
        'customers',
        'coal_consumption',
        'coal_purchases',
        'coal_stock',
        'supplier_payments',
        'suppliers',
        'vehicle_expenses',
        'vehicles',
        'wastage_transactions',
        'expenses',
        'rent_documents',
        'rent_payments',
        'rent_records',
        'capital_payment_history',
        'capital_investments',
        'daily_profit_summary',
        'customer_ledger_summary',
        'report_definitions'
    ];
    t TEXT;
BEGIN
    FOREACH t IN ARRAY business_tables LOOP
        IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = t) THEN
            EXECUTE format('TRUNCATE TABLE %I RESTART IDENTITY CASCADE', t);
            RAISE NOTICE 'Truncated table: %', t;
        ELSE
            RAISE NOTICE 'Table does not exist, skipping: %', t;
        END IF;
    END LOOP;
END $$;

-- Re-enable FK checks
SET session_replication_role = 'origin';

-- Re-initialize coal_stock with default record (id=1) since it's a singleton table
-- The CoalStockService expects a record with id=1 to exist
INSERT INTO coal_stock (id, opening_stock_tons, total_purchased_tons, total_consumed_tons, closing_stock_tons)
VALUES (1, 0, 0, 0, 0)
ON CONFLICT (id) DO UPDATE SET
    opening_stock_tons = 0,
    total_purchased_tons = 0,
    total_consumed_tons = 0,
    closing_stock_tons = 0;

-- Verify auth tables are preserved
DO $$
DECLARE
    auth_tables TEXT[] := ARRAY['employees', 'employee_skills', 'roles', 'entitlements', 'role_entitlements', 'user_accounts', 'user_account_roles'];
    t TEXT;
    cnt BIGINT;
BEGIN
    FOREACH t IN ARRAY auth_tables LOOP
        EXECUTE format('SELECT count(*) FROM %I', t) INTO cnt;
        RAISE NOTICE 'Table % has % rows', t, cnt;
    END LOOP;
END $$;