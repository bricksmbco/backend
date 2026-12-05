-- ==============================================================================
-- Flyway Migration V17: Add Supplier Payment Support to Payments Table
-- ==============================================================================

-- 1. Add direction column to track payment type (INCOMING = customer, OUTGOING = supplier)
ALTER TABLE payments ADD COLUMN IF NOT EXISTS direction VARCHAR(20) NOT NULL DEFAULT 'INCOMING';

-- 2. Make customer_id nullable (for supplier payments)
ALTER TABLE payments ALTER COLUMN customer_id DROP NOT NULL;

-- 3. Add supplier_id column for outgoing payments
ALTER TABLE payments ADD COLUMN IF NOT EXISTS supplier_id BIGINT;

-- 4. Add foreign key constraint for supplier
ALTER TABLE payments
ADD CONSTRAINT fk_payment_supplier FOREIGN KEY (supplier_id)
REFERENCES suppliers(id) ON DELETE SET NULL;

-- 5. Add check constraint for direction
ALTER TABLE payments
ADD CONSTRAINT chk_payment_direction CHECK (direction IN ('INCOMING', 'OUTGOING'));

-- 6. Create indexes for supplier payments
CREATE INDEX IF NOT EXISTS idx_payment_supplier ON payments(supplier_id);
CREATE INDEX IF NOT EXISTS idx_payment_direction ON payments(direction);

-- 7. Update existing records to have direction
UPDATE payments SET direction = 'INCOMING' WHERE direction IS NULL;
