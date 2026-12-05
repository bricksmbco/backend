-- ==============================================================================
-- Flyway Migration V13: Reports and Dashboard Schema
-- ==============================================================================

-- 1. Report Definitions (for tracking/report metadata)
CREATE TABLE report_definitions (
    id BIGSERIAL PRIMARY KEY,
    report_code VARCHAR(50) NOT NULL UNIQUE,
    report_name VARCHAR(200) NOT NULL,
    description TEXT,
    category VARCHAR(30) NOT NULL,
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_report_category CHECK (category IN (
        'SALES', 'CUSTOMER', 'PAYMENT', 'INVENTORY', 'PRODUCTION',
        'COAL', 'EXPENSE', 'WASTAGE', 'DISPATCH', 'PROFIT'
    ))
);

CREATE INDEX idx_report_code ON report_definitions(report_code);
CREATE INDEX idx_report_category ON report_definitions(category);

-- 2. Customer Ledger Summary (denormalized view data for reporting)
CREATE TABLE customer_ledger_summary (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    total_sales NUMERIC(12, 2) DEFAULT 0,
    total_payments NUMERIC(12, 2) DEFAULT 0,
    total_advances NUMERIC(12, 2) DEFAULT 0,
    total_refunds NUMERIC(12, 2) DEFAULT 0,
    outstanding_amount NUMERIC(12, 2) DEFAULT 0,
    last_updated TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_customer_ledger_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT uk_customer_ledger_unique UNIQUE (customer_id)
);

CREATE INDEX idx_customer_ledger_customer ON customer_ledger_summary(customer_id);

-- 3. Daily Profit Summary (for dashboard/reports)
CREATE TABLE daily_profit_summary (
    id BIGSERIAL PRIMARY KEY,
    summary_date DATE NOT NULL UNIQUE,
    total_revenue NUMERIC(14, 2) DEFAULT 0,
    total_production_cost NUMERIC(14, 2) DEFAULT 0,
    total_labour_cost NUMERIC(14, 2) DEFAULT 0,
    total_coal_cost NUMERIC(14, 2) DEFAULT 0,
    total_expenses NUMERIC(14, 2) DEFAULT 0,
    estimated_profit NUMERIC(14, 2) DEFAULT 0,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_daily_profit_date ON daily_profit_summary(summary_date);
