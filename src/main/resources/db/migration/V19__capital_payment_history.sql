CREATE TABLE IF NOT EXISTS capital_payment_history (
    id BIGSERIAL PRIMARY KEY,
    investment_id BIGINT NOT NULL,
    payment_amount DECIMAL(18,2) NOT NULL,
    payment_mode VARCHAR(20),
    reference_number VARCHAR(100),
    remarks TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_by VARCHAR(255),
    CONSTRAINT fk_payment_history_investment FOREIGN KEY (investment_id) REFERENCES capital_investments(id) ON DELETE CASCADE
);

CREATE INDEX idx_payment_history_investment ON capital_payment_history(investment_id);
CREATE INDEX idx_payment_history_created_at ON capital_payment_history(created_at DESC);
