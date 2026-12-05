-- ==============================================================================
-- Flyway Migration V5: Inventory Schema (Stock Tracking)
-- ==============================================================================

-- 1. Inventory Locations Table
CREATE TABLE inventory_locations (
    id BIGSERIAL PRIMARY KEY,
    location_code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100)
);

CREATE INDEX idx_inventory_location_code ON inventory_locations(location_code);
CREATE INDEX idx_inventory_location_active ON inventory_locations(active);

-- 2. Inventory Stock Table (Current balances per product/location)
CREATE TABLE inventory_stock (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    quantity_bricks BIGINT NOT NULL DEFAULT 0,
    minimum_threshold BIGINT NOT NULL DEFAULT 5000,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_stock_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT fk_stock_location FOREIGN KEY (location_id) REFERENCES inventory_locations(id) ON DELETE RESTRICT,
    CONSTRAINT uk_stock_product_location UNIQUE (product_id, location_id),
    CONSTRAINT chk_stock_quantity_non_negative CHECK (quantity_bricks >= 0)
);

CREATE INDEX idx_inventory_stock_product ON inventory_stock(product_id);
CREATE INDEX idx_inventory_stock_location ON inventory_stock(location_id);
CREATE INDEX idx_inventory_stock_quantity ON inventory_stock(quantity_bricks);

-- 3. Inventory Transactions Table (Immutable log)
CREATE TABLE inventory_transactions (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    quantity_bricks BIGINT NOT NULL,
    quantity_delta BIGINT NOT NULL,
    balance_after BIGINT NOT NULL,
    reference_type VARCHAR(50),
    reference_id BIGINT,
    transaction_date DATE NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    CONSTRAINT fk_transaction_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT fk_transaction_location FOREIGN KEY (location_id) REFERENCES inventory_locations(id) ON DELETE RESTRICT,
    CONSTRAINT chk_transaction_type CHECK (transaction_type IN ('STOCK_IN', 'STOCK_OUT', 'ADJUSTMENT')),
    CONSTRAINT chk_transaction_quantity_non_negative CHECK (quantity_bricks >= 0)
);

CREATE INDEX idx_inventory_transaction_product ON inventory_transactions(product_id);
CREATE INDEX idx_inventory_transaction_date ON inventory_transactions(transaction_date);
CREATE INDEX idx_inventory_transaction_type ON inventory_transactions(transaction_type);
CREATE INDEX idx_inventory_transaction_reference ON inventory_transactions(reference_type, reference_id);
