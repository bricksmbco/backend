-- ==============================================================================
-- Flyway Migration V14: Fix coal_stock audit columns to match BaseEntity
-- ==============================================================================

-- Drop the old last_updated column and recreate as updated_at if it exists
ALTER TABLE coal_stock DROP COLUMN IF EXISTS last_updated CASCADE;

-- Add all required audit columns if they don't exist
ALTER TABLE coal_stock
ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE coal_stock
ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

ALTER TABLE coal_stock
ADD COLUMN IF NOT EXISTS created_by VARCHAR(100);

ALTER TABLE coal_stock
ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100);
