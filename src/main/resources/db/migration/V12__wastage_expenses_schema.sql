-- ==============================================================================
-- Flyway Migration V12: Wastage and Expenses Schema
-- ==============================================================================

-- 1. Wastage Transactions
CREATE TABLE wastage_transactions (
    id BIGSERIAL PRIMARY KEY,
    waste_date DATE NOT NULL,
    batch_id BIGINT,
    quantity_bricks BIGINT NOT NULL,
    wastage_stage VARCHAR(30) NOT NULL,
    quality VARCHAR(20),
    reason VARCHAR(255),
    estimated_cost NUMERIC(12, 2) DEFAULT 0,
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_wastage_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id) ON DELETE SET NULL,
    CONSTRAINT chk_wastage_stage CHECK (wastage_stage IN (
        'RAW_MAKING', 'DRYING', 'TRANSPORT', 'KILN', 'SORTING', 'STORAGE'
    )),
    CONSTRAINT chk_wastage_quantity_positive CHECK (quantity_bricks > 0)
);

CREATE INDEX idx_wastage_date ON wastage_transactions(waste_date);
CREATE INDEX idx_wastage_batch ON wastage_transactions(batch_id);
CREATE INDEX idx_wastage_stage ON wastage_transactions(wastage_stage);

-- 2. Expenses Table
CREATE TABLE expenses (
    id BIGSERIAL PRIMARY KEY,
    expense_number VARCHAR(50) NOT NULL UNIQUE,
    expense_date DATE NOT NULL,
    category VARCHAR(30) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    supplier_id BIGINT,
    employee_id BIGINT,
    batch_id BIGINT,
    description VARCHAR(500),
    payment_mode VARCHAR(20),
    reference_number VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_expense_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE SET NULL,
    CONSTRAINT fk_expense_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE SET NULL,
    CONSTRAINT fk_expense_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id) ON DELETE SET NULL,
    CONSTRAINT chk_expense_category CHECK (category IN (
        'COAL', 'SOIL', 'TRACTOR', 'JCB', 'LABOUR', 'ELECTRICITY',
        'DIESEL', 'PETROL', 'LAND_RENT', 'CHIMNEY_RENT', 'VEHICLE',
        'FOOD', 'REPAIR', 'MAINTENANCE', 'OTHER'
    )),
    CONSTRAINT chk_expense_payment_mode CHECK (payment_mode IN ('CASH', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'OTHER')),
    CONSTRAINT chk_expense_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_expense_status CHECK (status IN ('ACTIVE', 'CANCELLED', 'REVERSED'))
);

CREATE INDEX idx_expense_number ON expenses(expense_number);
CREATE INDEX idx_expense_date ON expenses(expense_date);
CREATE INDEX idx_expense_category ON expenses(category);
CREATE INDEX idx_expense_batch ON expenses(batch_id);
CREATE INDEX idx_expense_status ON expenses(status);
