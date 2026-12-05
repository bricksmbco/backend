-- ==============================================================================
-- Flyway Migration V15: Rent Records Schema (with Land Details & Documents)
-- ==============================================================================

-- 1. Rent Records Table (Land Rent & Chimney Rent)
CREATE TABLE IF NOT EXISTS rent_records (
    id BIGSERIAL PRIMARY KEY,
    rent_number VARCHAR(50) NOT NULL UNIQUE,
    rent_type VARCHAR(20) NOT NULL,
    owner_name VARCHAR(200) NOT NULL,
    owner_mobile VARCHAR(20),
    owner_address TEXT,
    khasra VARCHAR(50),
    kata VARCHAR(50),
    plot_number VARCHAR(50),
    survey_number VARCHAR(50),
    village VARCHAR(100),
    taluka VARCHAR(100),
    district VARCHAR(100),
    state VARCHAR(100),
    land_area NUMERIC(10, 2),
    land_area_unit VARCHAR(20),
    land_type VARCHAR(50),
    rent_amount NUMERIC(12, 2) NOT NULL,
    rent_period VARCHAR(20),
    valid_from DATE NOT NULL,
    valid_until DATE,
    payment_mode VARCHAR(20),
    reference_number VARCHAR(100),
    remarks TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT chk_rent_type CHECK (rent_type IN ('LAND_RENT', 'CHIMNEY_RENT')),
    CONSTRAINT chk_rent_payment_mode CHECK (payment_mode IN ('CASH', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'OTHER')),
    CONSTRAINT chk_rent_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT chk_rent_amount_positive CHECK (rent_amount > 0)
);

CREATE INDEX IF NOT EXISTS idx_rent_number ON rent_records(rent_number);
CREATE INDEX IF NOT EXISTS idx_rent_type ON rent_records(rent_type);
CREATE INDEX IF NOT EXISTS idx_rent_owner ON rent_records(owner_name);
CREATE INDEX IF NOT EXISTS idx_rent_khasra ON rent_records(khasra);
CREATE INDEX IF NOT EXISTS idx_rent_valid_from ON rent_records(valid_from);
CREATE INDEX IF NOT EXISTS idx_rent_status ON rent_records(status);

-- 2. Rent Documents Table (separate table for multiple documents per rent)
CREATE TABLE IF NOT EXISTS rent_documents (
    id BIGSERIAL PRIMARY KEY,
    rent_record_id BIGINT NOT NULL,
    document_name VARCHAR(200) NOT NULL,
    document_type VARCHAR(50) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    mime_type VARCHAR(100),
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'UPLOADED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_rent_doc_rent FOREIGN KEY (rent_record_id)
        REFERENCES rent_records(id) ON DELETE CASCADE,
    CONSTRAINT chk_rent_doc_type CHECK (document_type IN ('DEED', 'LEASE_AGREEMENT', 'OWNER_CERTIFICATE', 'TAX_RECEIPT', 'PAYMENT_RECEIPT', 'SURVEY_MAP', 'ID_PROOF', 'OTHER')),
    CONSTRAINT chk_rent_doc_status CHECK (status IN ('UPLOADED', 'DELETED', 'VERIFIED'))
);

CREATE INDEX IF NOT EXISTS idx_rent_doc_rent_id ON rent_documents(rent_record_id);
CREATE INDEX IF NOT EXISTS idx_rent_doc_type ON rent_documents(document_type);
