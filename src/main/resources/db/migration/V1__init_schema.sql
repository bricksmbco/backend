-- ==============================================================================
-- Flyway Migration V1: Initial Schema for Employee, UserAccount, Role, Entitlement
-- ==============================================================================

-- 1. Employees Table
CREATE TABLE employees (
    id BIGSERIAL PRIMARY KEY,
    employee_code VARCHAR(50) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    mobile VARCHAR(20) NOT NULL,
    email VARCHAR(150),
    address TEXT,
    joining_date DATE NOT NULL,
    designation VARCHAR(100) NOT NULL,
    employment_type VARCHAR(50) NOT NULL,
    daily_wage NUMERIC(12, 2),
    monthly_salary NUMERIC(12, 2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uk_employee_code UNIQUE (employee_code),
    CONSTRAINT uk_employee_mobile UNIQUE (mobile)
);

CREATE INDEX idx_employee_code ON employees (employee_code);
CREATE INDEX idx_employee_mobile ON employees (mobile);
CREATE INDEX idx_employee_active ON employees (active);

-- 2. Employee Skills / Responsibilities Table
CREATE TABLE employee_skills (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT fk_employee_skill_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT uk_employee_skill UNIQUE (employee_id, skill_name)
);

CREATE INDEX idx_employee_skill_employee_id ON employee_skills (employee_id);

-- 3. Roles Table
CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uk_role_name UNIQUE (name)
);

CREATE INDEX idx_role_name ON roles (name);

-- 4. Entitlements Table
CREATE TABLE entitlements (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    module VARCHAR(50) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uk_entitlement_code UNIQUE (code)
);

CREATE INDEX idx_entitlement_code ON entitlements (code);
CREATE INDEX idx_entitlement_module ON entitlements (module);

-- 5. Role-Entitlement Mapping Table (Many-to-Many)
CREATE TABLE role_entitlements (
    role_id BIGINT NOT NULL,
    entitlement_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, entitlement_id),
    CONSTRAINT fk_re_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_re_entitlement FOREIGN KEY (entitlement_id) REFERENCES entitlements(id) ON DELETE CASCADE
);

-- 6. User Accounts Table
CREATE TABLE user_accounts (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    employee_id BIGINT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT uk_user_username UNIQUE (username),
    CONSTRAINT uk_user_employee_id UNIQUE (employee_id),
    CONSTRAINT fk_user_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE RESTRICT
);

CREATE INDEX idx_user_username ON user_accounts (username);
CREATE INDEX idx_user_employee_id ON user_accounts (employee_id);

-- 7. User Account-Role Mapping Table (Many-to-Many)
CREATE TABLE user_account_roles (
    user_account_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_account_id, role_id),
    CONSTRAINT fk_uar_user FOREIGN KEY (user_account_id) REFERENCES user_accounts(id) ON DELETE CASCADE,
    CONSTRAINT fk_uar_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);
