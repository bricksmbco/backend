-- ==============================================================================
-- Flyway Migration V27: Seed DISPATCH_DELETE entitlement and grant to ROLE_ADMIN
-- ==============================================================================
-- DispatchController deletes are gated on DISPATCH_DELETE, which was never
-- seeded (V2 only created DISPATCH_CREATE / VIEW / UPDATE). BootstrapService
-- only grants entitlements that exist in the table, so admin would 403 on
-- dispatch deletion. Seed it and grant to ROLE_ADMIN (same pattern as V24/V26).
-- ==============================================================================

INSERT INTO entitlements (code, description, module, active, created_by) VALUES
('DISPATCH_DELETE', 'Delete planned dispatch records', 'DISPATCH', TRUE, 'SYSTEM')
ON CONFLICT (code) DO NOTHING;

DO $$
DECLARE
    admin_role_id BIGINT;
BEGIN
    SELECT id INTO admin_role_id FROM roles WHERE name = 'ROLE_ADMIN';
    IF admin_role_id IS NULL THEN
        RAISE EXCEPTION 'ROLE_ADMIN not found';
    END IF;

    INSERT INTO role_entitlements (role_id, entitlement_id)
    SELECT admin_role_id, id FROM entitlements WHERE code = 'DISPATCH_DELETE'
    ON CONFLICT (role_id, entitlement_id) DO NOTHING;

    RAISE NOTICE 'DISPATCH_DELETE granted to ROLE_ADMIN';
END $$;
