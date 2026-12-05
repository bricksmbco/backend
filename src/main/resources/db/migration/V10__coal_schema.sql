-- ==============================================================================
-- Flyway Migration V10: Coal Inventory Schema
-- ==============================================================================

-- 1. Coal Suppliers Table (can be merged with general suppliers later)
-- This is handled in V11__suppliers_vehicles_schema.sql

-- 2. Coal Purchases Table
CREATE TABLE coal_purchases (
    id BIGSERIAL PRIMARY KEY,
    purchase_number VARCHAR(50) NOT NULL UNIQUE,
    supplier_id BIGINT,
    purchase_date DATE NOT NULL,
    quantity_tons NUMERIC(10, 2) NOT NULL,
    price_per_ton NUMERIC(12, 2) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    transportation_cost NUMERIC(12, 2) DEFAULT 0,
    loading_unloading_cost NUMERIC(12, 2) DEFAULT 0,
    truck_number VARCHAR(50),
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT chk_coal_quantity_positive CHECK (quantity_tons > 0),
    CONSTRAINT chk_coal_price_positive CHECK (price_per_ton > 0)
);

CREATE INDEX idx_coal_purchase_number ON coal_purchases(purchase_number);
CREATE INDEX idx_coal_purchase_supplier ON coal_purchases(supplier_id);
CREATE INDEX idx_coal_purchase_date ON coal_purchases(purchase_date);

-- 3. Coal Consumption Table
CREATE TABLE coal_consumption (
    id BIGSERIAL PRIMARY KEY,
    consumption_date DATE NOT NULL,
    batch_id BIGINT,
    quantity_consumed_tons NUMERIC(10, 2) NOT NULL,
    shift VARCHAR(20),
    worker_id BIGINT,
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_coal_consumption_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id) ON DELETE SET NULL,
    CONSTRAINT fk_coal_consumption_worker FOREIGN KEY (worker_id) REFERENCES employees(id) ON DELETE SET NULL,
    CONSTRAINT chk_coal_consumption_positive CHECK (quantity_consumed_tons > 0)
);

CREATE INDEX idx_coal_consumption_date ON coal_consumption(consumption_date);
CREATE INDEX idx_coal_consumption_batch ON coal_consumption(batch_id);
CREATE INDEX idx_coal_consumption_worker ON coal_consumption(worker_id);

-- 4. Coal Stock Summary (Current stock tracking)
CREATE TABLE coal_stock (
    id BIGSERIAL PRIMARY KEY,
    opening_stock_tons NUMERIC(10, 2) NOT NULL DEFAULT 0,
    total_purchased_tons NUMERIC(10, 2) NOT NULL DEFAULT 0,
    total_consumed_tons NUMERIC(10, 2) NOT NULL DEFAULT 0,
    closing_stock_tons NUMERIC(10, 2) NOT NULL DEFAULT 0,
    last_updated TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100)
);

-- Insert initial record
INSERT INTO coal_stock (opening_stock_tons, total_purchased_tons, total_consumed_tons, closing_stock_tons)
VALUES (0, 0, 0, 0);
