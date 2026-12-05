-- ==============================================================================
-- Flyway Migration V7: Production Schema
-- ==============================================================================

-- 1. Production Batches Table
CREATE TABLE production_batches (
    id BIGSERIAL PRIMARY KEY,
    batch_number VARCHAR(50) NOT NULL UNIQUE,
    production_date DATE NOT NULL,
    raw_brick_quantity BIGINT NOT NULL,
    production_location VARCHAR(200),
    soil_quantity NUMERIC(12, 2),
    soil_unit VARCHAR(20),
    labour_cost NUMERIC(12, 2) DEFAULT 0,
    tractor_cost NUMERIC(12, 2) DEFAULT 0,
    jcb_cost NUMERIC(12, 2) DEFAULT 0,
    water_electricity_cost NUMERIC(12, 2) DEFAULT 0,
    other_cost NUMERIC(12, 2) DEFAULT 0,
    total_production_cost NUMERIC(12, 2) DEFAULT 0,
    current_stage VARCHAR(30) NOT NULL DEFAULT 'RAW_PRODUCTION',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT chk_batch_stage CHECK (current_stage IN (
        'RAW_PRODUCTION', 'DRYING', 'KILN_LOADING', 'FIRING', 'COOLING', 'SORTING', 'COMPLETED'
    )),
    CONSTRAINT chk_batch_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_production_batch_number ON production_batches(batch_number);
CREATE INDEX idx_production_batch_date ON production_batches(production_date);
CREATE INDEX idx_production_batch_stage ON production_batches(current_stage);
CREATE INDEX idx_production_batch_status ON production_batches(status);

-- 2. Production Stage Transitions Table (Audit log)
CREATE TABLE production_stage_transitions (
    id BIGSERIAL PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    from_stage VARCHAR(30),
    to_stage VARCHAR(30) NOT NULL,
    transition_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    quantity_at_stage BIGINT,
    loss_quantity BIGINT DEFAULT 0,
    loss_reason VARCHAR(255),
    remarks TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    CONSTRAINT fk_stage_transition_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id) ON DELETE CASCADE
);

CREATE INDEX idx_stage_transition_batch ON production_stage_transitions(batch_id);
CREATE INDEX idx_stage_transition_date ON production_stage_transitions(transition_date);

-- 3. Production Output (Quality-wise sorting results)
CREATE TABLE production_outputs (
    id BIGSERIAL PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity_bricks BIGINT NOT NULL,
    sorting_date DATE NOT NULL,
    remarks VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_output_batch FOREIGN KEY (batch_id) REFERENCES production_batches(id) ON DELETE RESTRICT,
    CONSTRAINT fk_output_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT chk_output_quantity_positive CHECK (quantity_bricks > 0)
);

CREATE INDEX idx_production_output_batch ON production_outputs(batch_id);
CREATE INDEX idx_production_output_product ON production_outputs(product_id);
CREATE INDEX idx_production_output_date ON production_outputs(sorting_date);
