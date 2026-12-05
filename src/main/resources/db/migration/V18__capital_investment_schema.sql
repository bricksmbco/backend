-- Capital Investment Schema
CREATE TABLE IF NOT EXISTS capital_investments (
    id BIGSERIAL PRIMARY KEY,
    investment_number VARCHAR(50) NOT NULL UNIQUE,
    year INTEGER NOT NULL,
    investor_name VARCHAR(200) NOT NULL,
    contact_mobile VARCHAR(20),
    investment_type VARCHAR(50) NOT NULL,
    total_amount DECIMAL(18, 2) NOT NULL,
    invested_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
    remaining_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
    investment_date DATE NOT NULL,
    payment_mode VARCHAR(20),
    reference_number VARCHAR(100),
    remarks TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    created_by VARCHAR(255),
    updated_by VARCHAR(255)
);

COMMENT ON COLUMN capital_investments.investment_type IS 'SHARE, LOAN, PARTNERSHIP, OTHER';
COMMENT ON COLUMN capital_investments.payment_mode IS 'CASH, CHEQUE, BANK_TRANSFER, UPI, OTHER';
COMMENT ON COLUMN capital_investments.status IS 'ACTIVE, COMPLETED, CANCELLED';

CREATE INDEX idx_capital_investments_year ON capital_investments(year);
CREATE INDEX idx_capital_investments_investor_name ON capital_investments(investor_name);
CREATE INDEX idx_capital_investments_status ON capital_investments(status);
