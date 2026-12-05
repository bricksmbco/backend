-- ==============================================================================
-- Flyway Migration V9: Payments Schema
-- ==============================================================================

-- 1. Payments Table
CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,
    payment_number VARCHAR(50) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    order_id BIGINT,
    payment_date DATE NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    reference_number VARCHAR(100),
    payment_type VARCHAR(20) NOT NULL DEFAULT 'ORDER_PAYMENT',
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_payment_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_payment_mode CHECK (payment_mode IN ('CASH', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'OTHER')),
    CONSTRAINT chk_payment_type CHECK (payment_type IN ('ORDER_PAYMENT', 'ADVANCE', 'REFUND')),
    CONSTRAINT chk_payment_status CHECK (status IN ('COMPLETED', 'PENDING', 'CANCELLED', 'REVERSED')),
    CONSTRAINT chk_payment_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_payment_number ON payments(payment_number);
CREATE INDEX idx_payment_customer ON payments(customer_id);
CREATE INDEX idx_payment_order ON payments(order_id);
CREATE INDEX idx_payment_date ON payments(payment_date);
CREATE INDEX idx_payment_status ON payments(status);
CREATE INDEX idx_payment_type ON payments(payment_type);
