-- ==============================================================================
-- Flyway Migration V22: Fix Production Stage Check Constraint
-- ==============================================================================

-- Update the check constraint on production_batches.current_stage to match new enum values
ALTER TABLE production_batches DROP CONSTRAINT IF EXISTS chk_batch_stage;

ALTER TABLE production_batches ADD CONSTRAINT chk_batch_stage CHECK (current_stage IN (
    'RAW', 'DRYING', 'LOADING', 'FIRING', 'COOLING', 'UNLOADING', 'SORTING', 'COMPLETED'
));

-- Also update production_stage_transitions from_stage/to_stage if needed
-- (they are just VARCHAR, so no constraint change needed unless we add one)

-- Update any existing batches that have old stage values
UPDATE production_batches
SET current_stage = CASE
    WHEN current_stage = 'RAW_PRODUCTION' THEN 'RAW'
    WHEN current_stage = 'KILN_LOADING' THEN 'LOADING'
    ELSE current_stage
END
WHERE current_stage IN ('RAW_PRODUCTION', 'KILN_LOADING');
