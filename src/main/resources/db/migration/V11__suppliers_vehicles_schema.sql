-- ==============================================================================
-- Flyway Migration V11: Suppliers and Vehicles Schema
-- ==============================================================================

-- 1. Suppliers Table
CREATE TABLE suppliers (
    id BIGSERIAL PRIMARY KEY,
    supplier_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    mobile VARCHAR(20) NOT NULL,
    address TEXT,
    gstin VARCHAR(15),
    supplier_type VARCHAR(20) NOT NULL,
    opening_balance NUMERIC(12, 2) DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT chk_supplier_type CHECK (supplier_type IN ('COAL', 'SOIL', 'WOOD', 'DIESEL', 'LABOUR', 'OTHER'))
);

CREATE INDEX idx_supplier_code ON suppliers(supplier_code);
CREATE INDEX idx_supplier_type ON suppliers(supplier_type);
CREATE INDEX idx_supplier_active ON suppliers(active);

-- Add foreign key to coal_purchases
ALTER TABLE coal_purchases
ADD CONSTRAINT fk_coal_purchase_supplier
FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE SET NULL;

-- 2. Vehicles Table
CREATE TABLE vehicles (
    id BIGSERIAL PRIMARY KEY,
    vehicle_number VARCHAR(50) NOT NULL UNIQUE,
    vehicle_type VARCHAR(50) NOT NULL,
    owner_name VARCHAR(100),
    driver_name VARCHAR(100),
    fuel_type VARCHAR(20),
    capacity_trolleys INTEGER,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT chk_vehicle_type CHECK (vehicle_type IN ('TRACTOR', 'TRUCK', 'TEMPO', 'OTHER')),
    CONSTRAINT chk_fuel_type CHECK (fuel_type IN ('DIESEL', 'PETROL', 'CNG', 'ELECTRIC', 'OTHER'))
);

CREATE INDEX idx_vehicle_number ON vehicles(vehicle_number);
CREATE INDEX idx_vehicle_type ON vehicles(vehicle_type);
CREATE INDEX idx_vehicle_active ON vehicles(active);

-- Add foreign key to dispatches
ALTER TABLE dispatches
ADD CONSTRAINT fk_dispatch_vehicle
FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE SET NULL;

-- 3. Vehicle Expenses Table
CREATE TABLE vehicle_expenses (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    expense_date DATE NOT NULL,
    expense_type VARCHAR(30) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    quantity NUMERIC(10, 2),
    unit VARCHAR(20),
    remarks VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    CONSTRAINT fk_vehicle_expense_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
    CONSTRAINT chk_vehicle_expense_type CHECK (expense_type IN ('FUEL', 'MAINTENANCE', 'REPAIR', 'INSURANCE', 'OTHER')),
    CONSTRAINT chk_vehicle_expense_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_vehicle_expense_vehicle ON vehicle_expenses(vehicle_id);
CREATE INDEX idx_vehicle_expense_date ON vehicle_expenses(expense_date);
CREATE INDEX idx_vehicle_expense_type ON vehicle_expenses(expense_type);
