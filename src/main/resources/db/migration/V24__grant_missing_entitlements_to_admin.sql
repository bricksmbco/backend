-- ==============================================================================
-- Flyway Migration V24: Grant missing entitlements to ROLE_ADMIN
-- ==============================================================================
-- BootstrapService only grants ALL entitlements when ROLE_ADMIN is first created.
-- When new entitlement constants are added (INVENTORY_CREATE/UPDATE/DELETE,
-- PRODUCTION_DELETE), they don't get retroactively granted. This migration
-- explicitly adds them.
-- ==============================================================================

-- Ensure ROLE_ADMIN exists
DO $$
DECLARE
    admin_role_id BIGINT;
BEGIN
    SELECT id INTO admin_role_id FROM roles WHERE name = 'ROLE_ADMIN';
    IF admin_role_id IS NULL THEN
        RAISE EXCEPTION 'ROLE_ADMIN not found';
    END IF;

    -- Grant INVENTORY_CREATE
    INSERT INTO role_entitlements (role_id, entitlement_id)
    SELECT admin_role_id, id FROM entitlements WHERE code = 'INVENTORY_CREATE'
    ON CONFLICT (role_id, entitlement_id) DO NOTHING;

    -- Grant INVENTORY_UPDATE
    INSERT INTO role_entitlements (role_id, entitlement_id)
    SELECT admin_role_id, id FROM entitlements WHERE code = 'INVENTORY_UPDATE'
    ON CONFLICT (role_id, entitlement_id) DO NOTHING;

    -- Grant INVENTORY_DELETE
    INSERT INTO role_entitlements (role_id, entitlement_id)
    SELECT admin_role_id, id FROM entitlements WHERE code = 'INVENTORY_DELETE'
    ON CONFLICT (role_id, entitlement_id) DO NOTHING;

    -- Grant PRODUCTION_DELETE
    INSERT INTO role_entitlements (role_id, entitlement_id)
    SELECT admin_role_id, id FROM entitlements WHERE code = 'PRODUCTION_DELETE'
    ON CONFLICT (role_id, entitlement_id) DO NOTHING;

    RAISE NOTICE 'Missing entitlements granted to ROLE_ADMIN';
END $$;

-- Verify
SELECT r.name, e.code
FROM role_entitlements re
JOIN roles r ON r.id = re.role_id
JOIN entitlements e ON e.id = re.entitlement_id
WHERE r.name = 'ROLE_ADMIN'
AND e.code IN ('INVENTORY_CREATE', 'INVENTORY_UPDATE', 'INVENTORY_DELETE', 'PRODUCTION_DELETE');