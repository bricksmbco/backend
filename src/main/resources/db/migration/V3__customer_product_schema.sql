-- ==============================================================================
-- Flyway Migration V3: Customer, Product & Pricing Schema
-- ==============================================================================

-- 1. Customers Table
CREATE TABLE customers (
    id BIGSERIAL PRIMARY KEY,
    customer_code VARCHAR(50) NOT NULL,
    name VARCHAR(200) NOT NULL,
    mobile VARCHAR(20) NOT NULL,
    alternate_mobile VARCHAR(20),
    address TEXT,
    village VARCHAR(100),
    district VARCHAR(100),
    state VARCHAR(100),
    gstin VARCHAR(15),
    credit_limit NUMERIC(12, 2) DEFAULT 0.00,
    opening_balance NUMERIC(12, 2) DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uk_customer_code UNIQUE (customer_code)
);

CREATE INDEX idx_customer_code ON customers (customer_code);
CREATE INDEX idx_customer_mobile ON customers (mobile);
CREATE INDEX idx_customer_active ON customers (active);
CREATE INDEX idx_customer_village_district ON customers (village, district);

-- 2. Products Table (Brick Quality Grades)
CREATE TABLE products (
    id BIGSERIAL PRIMARY KEY,
    product_code VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    bricks_per_trolley INTEGER NOT NULL DEFAULT 1500,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uk_product_code UNIQUE (product_code)
);

CREATE INDEX idx_product_code ON products (product_code);
CREATE INDEX idx_product_active ON products (active);

-- 3. Product Price History Table
CREATE TABLE product_prices (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    price_per_trolley NUMERIC(12, 2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_product_price_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE CASCADE
);

CREATE INDEX idx_product_price_product_id ON product_prices (product_id);
CREATE INDEX idx_product_price_effective_dates ON product_prices (effective_from, effective_to);
