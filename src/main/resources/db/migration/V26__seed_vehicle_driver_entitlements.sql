-- ==============================================================================
-- Flyway Migration V26: Seed vehicle/driver entitlements and grant to ROLE_ADMIN
-- ==============================================================================
-- V2 seeded VEHICLE_CREATE / VEHICLE_VIEW / VEHICLE_UPDATE but the vehicle
-- delete endpoint expects VEHICLE_DELETE, which was never seeded — so admin
-- got a 403 on vehicle deletion. BootstrapService only grants entitlements
-- that exist when a role is created, so seed the full set now and grant it
-- to ROLE_ADMIN explicitly (same pattern as V24).
-- ==============================================================================

INSERT INTO entitlements (code, description, module, active, created_by) VALUES
('VEHICLE_DELETE',         'Delete vehicle records', 'VEHICLE', TRUE, 'SYSTEM'),
('VEHICLE_EXPENSE_CREATE', 'Record fuel, maintenance and other vehicle expenses', 'VEHICLE', TRUE, 'SYSTEM'),
('VEHICLE_EXPENSE_DELETE', 'Delete vehicle expense records', 'VEHICLE', TRUE, 'SYSTEM'),
('DRIVER_VIEW',            'View driver records and eligibility', 'DRIVER', TRUE, 'SYSTEM'),
('DRIVER_CREATE',          'Register new drivers', 'DRIVER', TRUE, 'SYSTEM'),
('DRIVER_UPDATE',          'Update driver records', 'DRIVER', TRUE, 'SYSTEM'),
('DRIVER_DELETE',          'Delete driver records', 'DRIVER', TRUE, 'SYSTEM')
ON CONFLICT (code) DO NOTHING;

-- Ensure ROLE_ADMIN exists
DO $$
DECLARE
    admin_role_id BIGINT;
BEGIN
    SELECT id INTO admin_role_id FROM roles WHERE name = 'ROLE_ADMIN';
    IF admin_role_id IS NULL THEN
        RAISE EXCEPTION 'ROLE_ADMIN not found';
    END IF;

    INSERT INTO role_entitlements (role_id, entitlement_id)
    SELECT admin_role_id, id FROM entitlements
    WHERE code IN ('VEHICLE_DELETE', 'VEHICLE_EXPENSE_CREATE', 'VEHICLE_EXPENSE_DELETE',
                   'DRIVER_VIEW', 'DRIVER_CREATE', 'DRIVER_UPDATE', 'DRIVER_DELETE')
    ON CONFLICT (role_id, entitlement_id) DO NOTHING;

    RAISE NOTICE 'Vehicle and driver entitlements granted to ROLE_ADMIN';
END $$;

-- Verify
SELECT r.name, e.code
FROM role_entitlements re
JOIN roles r ON r.id = re.role_id
JOIN entitlements e ON e.id = re.entitlement_id
WHERE r.name = 'ROLE_ADMIN'
AND e.code IN ('VEHICLE_DELETE', 'VEHICLE_EXPENSE_CREATE', 'VEHICLE_EXPENSE_DELETE',
               'DRIVER_VIEW', 'DRIVER_CREATE', 'DRIVER_UPDATE', 'DRIVER_DELETE');
