-- ==============================================================================
-- Flyway Migration V8: Sales Orders Schema
-- ==============================================================================

-- 1. Sales Orders Table
CREATE TABLE sales_orders (
    id BIGSERIAL PRIMARY KEY,
    order_number VARCHAR(50) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    order_date DATE NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    advance_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    balance_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_sales_order_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_order_status CHECK (status IN (
        'CREATED', 'CONFIRMED', 'PARTIALLY_PAID', 'PAID', 'DISPATCHED', 'COMPLETED', 'CANCELLED'
    )),
    CONSTRAINT chk_order_amounts CHECK (total_amount >= 0 AND advance_amount >= 0 AND balance_amount >= 0)
);

CREATE INDEX idx_sales_order_number ON sales_orders(order_number);
CREATE INDEX idx_sales_order_customer ON sales_orders(customer_id);
CREATE INDEX idx_sales_order_date ON sales_orders(order_date);
CREATE INDEX idx_sales_order_status ON sales_orders(status);

-- 2. Sales Order Items Table
CREATE TABLE sales_order_items (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity_bricks BIGINT NOT NULL,
    quantity_trolleys NUMERIC(10, 2),
    rate_per_trolley NUMERIC(12, 2) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES sales_orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_item_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT chk_item_quantity_positive CHECK (quantity_bricks > 0),
    CONSTRAINT chk_item_rate_positive CHECK (rate_per_trolley > 0),
    CONSTRAINT chk_item_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_sales_order_item_order ON sales_order_items(order_id);
CREATE INDEX idx_sales_order_item_product ON sales_order_items(product_id);

-- 3. Dispatch Table
CREATE TABLE dispatches (
    id BIGSERIAL PRIMARY KEY,
    dispatch_number VARCHAR(50) NOT NULL UNIQUE,
    order_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    dispatch_date DATE NOT NULL,
    vehicle_id BIGINT,
    driver_name VARCHAR(100),
    loading_location VARCHAR(200),
    destination VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_dispatch_order FOREIGN KEY (order_id) REFERENCES sales_orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_dispatch_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_dispatch_status CHECK (status IN ('PLANNED', 'LOADING', 'DISPATCHED', 'DELIVERED', 'CANCELLED'))
);

CREATE INDEX idx_dispatch_number ON dispatches(dispatch_number);
CREATE INDEX idx_dispatch_order ON dispatches(order_id);
CREATE INDEX idx_dispatch_customer ON dispatches(customer_id);
CREATE INDEX idx_dispatch_date ON dispatches(dispatch_date);
CREATE INDEX idx_dispatch_status ON dispatches(status);

-- 4. Dispatch Items Table
CREATE TABLE dispatch_items (
    id BIGSERIAL PRIMARY KEY,
    dispatch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity_bricks BIGINT NOT NULL,
    quantity_trolleys NUMERIC(10, 2),
    location_id BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    CONSTRAINT fk_dispatch_item_dispatch FOREIGN KEY (dispatch_id) REFERENCES dispatches(id) ON DELETE CASCADE,
    CONSTRAINT fk_dispatch_item_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT fk_dispatch_item_location FOREIGN KEY (location_id) REFERENCES inventory_locations(id) ON DELETE RESTRICT,
    CONSTRAINT chk_dispatch_item_quantity_positive CHECK (quantity_bricks > 0)
);

CREATE INDEX idx_dispatch_item_dispatch ON dispatch_items(dispatch_id);
CREATE INDEX idx_dispatch_item_product ON dispatch_items(product_id);
CREATE INDEX idx_dispatch_item_location ON dispatch_items(location_id);
