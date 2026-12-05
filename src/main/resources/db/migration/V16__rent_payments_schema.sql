-- ==============================================================================
-- Flyway Migration V16: Rent Payment Tracking Schema
-- ==============================================================================

-- 1. Add payment tracking summary fields to rent_records
ALTER TABLE rent_records
    ADD COLUMN IF NOT EXISTS total_paid NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS outstanding_balance NUMERIC(12, 2) NOT NULL DEFAULT 0.00;

-- Backfill outstanding_balance for existing records
UPDATE rent_records
SET outstanding_balance = rent_amount - total_paid
WHERE outstanding_balance = 0.00 AND rent_amount > 0.00;

-- 2. Create rent_payments table
CREATE TABLE IF NOT EXISTS rent_payments (
    id BIGSERIAL PRIMARY KEY,
    rent_record_id BIGINT NOT NULL,
    payment_number VARCHAR(50) NOT NULL UNIQUE,
    payment_date DATE NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    reference_number VARCHAR(100),
    remarks TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_rent_payment_rent FOREIGN KEY (rent_record_id)
        REFERENCES rent_records(id) ON DELETE CASCADE,
    CONSTRAINT chk_rent_payment_mode CHECK (payment_mode IN ('CASH', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'OTHER')),
    CONSTRAINT chk_rent_payment_status CHECK (status IN ('COMPLETED', 'PENDING', 'CANCELLED', 'REVERSED')),
    CONSTRAINT chk_rent_payment_amount_positive CHECK (amount > 0)
);

CREATE INDEX IF NOT EXISTS idx_rent_payment_rent_id ON rent_payments(rent_record_id);
CREATE INDEX IF NOT EXISTS idx_rent_payment_date ON rent_payments(payment_date);
CREATE INDEX IF NOT EXISTS idx_rent_payment_status ON rent_payments(status);
