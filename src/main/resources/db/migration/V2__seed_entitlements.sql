-- ==============================================================================
-- Flyway Migration V2: Seed System Entitlements
-- ==============================================================================

INSERT INTO entitlements (code, description, module, active, created_by) VALUES
-- Employee Management
('EMPLOYEE_CREATE', 'Create new employees', 'EMPLOYEE', TRUE, 'SYSTEM'),
('EMPLOYEE_VIEW', 'View employee details and list', 'EMPLOYEE', TRUE, 'SYSTEM'),
('EMPLOYEE_UPDATE', 'Update existing employee details', 'EMPLOYEE', TRUE, 'SYSTEM'),
('EMPLOYEE_DELETE', 'Deactivate or delete employees', 'EMPLOYEE', TRUE, 'SYSTEM'),

-- User & Access Management
('USER_CREATE', 'Create user accounts for employees', 'AUTH', TRUE, 'SYSTEM'),
('USER_VIEW', 'View user accounts', 'AUTH', TRUE, 'SYSTEM'),
('USER_UPDATE', 'Update user accounts and password', 'AUTH', TRUE, 'SYSTEM'),
('ROLE_MANAGE', 'Manage roles and assign entitlements', 'AUTH', TRUE, 'SYSTEM'),

-- Customer Management
('CUSTOMER_CREATE', 'Create new customer records', 'CUSTOMER', TRUE, 'SYSTEM'),
('CUSTOMER_VIEW', 'View customer details and lists', 'CUSTOMER', TRUE, 'SYSTEM'),
('CUSTOMER_UPDATE', 'Update customer information', 'CUSTOMER', TRUE, 'SYSTEM'),
('CUSTOMER_DELETE', 'Deactivate customer records', 'CUSTOMER', TRUE, 'SYSTEM'),

-- Product & Pricing Management
('PRODUCT_CREATE', 'Create brick products and qualities', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_VIEW', 'View brick products and prices', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_UPDATE', 'Update products and configure pricing', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_DELETE', 'Delete brick products', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_PRICE_CREATE', 'Add new price configurations for products', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_PRICE_UPDATE', 'Update existing price configurations', 'PRODUCT', TRUE, 'SYSTEM'),
('PRODUCT_PRICE_DELETE', 'Delete price configurations', 'PRODUCT', TRUE, 'SYSTEM'),

-- Inventory Management
('INVENTORY_VIEW', 'View current stock levels and inventory', 'INVENTORY', TRUE, 'SYSTEM'),
('INVENTORY_ADJUST', 'Make manual adjustments to inventory', 'INVENTORY', TRUE, 'SYSTEM'),
('INVENTORY_TRANSFER', 'Transfer stock between locations', 'INVENTORY', TRUE, 'SYSTEM'),

-- Production Management
('PRODUCTION_CREATE', 'Create new production batches', 'PRODUCTION', TRUE, 'SYSTEM'),
('PRODUCTION_VIEW', 'View production batches and stages', 'PRODUCTION', TRUE, 'SYSTEM'),
('PRODUCTION_UPDATE', 'Advance production stage and record losses', 'PRODUCTION', TRUE, 'SYSTEM'),

-- Sales & Orders
('ORDER_CREATE', 'Create new sales orders', 'ORDER', TRUE, 'SYSTEM'),
('ORDER_VIEW', 'View sales orders and items', 'ORDER', TRUE, 'SYSTEM'),
('ORDER_UPDATE', 'Update sales orders', 'ORDER', TRUE, 'SYSTEM'),
('ORDER_CANCEL', 'Cancel sales orders', 'ORDER', TRUE, 'SYSTEM'),

-- Payments
('PAYMENT_CREATE', 'Record payments and advances', 'PAYMENT', TRUE, 'SYSTEM'),
('PAYMENT_VIEW', 'View payment records and history', 'PAYMENT', TRUE, 'SYSTEM'),

-- Dispatch
('DISPATCH_CREATE', 'Create and schedule dispatches', 'DISPATCH', TRUE, 'SYSTEM'),
('DISPATCH_VIEW', 'View dispatch records', 'DISPATCH', TRUE, 'SYSTEM'),
('DISPATCH_UPDATE', 'Update dispatch status and delivery', 'DISPATCH', TRUE, 'SYSTEM'),

-- Coal Management
('COAL_PURCHASE_CREATE', 'Record coal purchases and inward stock', 'COAL', TRUE, 'SYSTEM'),
('COAL_CONSUMPTION_CREATE', 'Record daily coal consumption', 'COAL', TRUE, 'SYSTEM'),
('COAL_VIEW', 'View coal stock, purchases, and consumption', 'COAL', TRUE, 'SYSTEM'),

-- Supplier Management
('SUPPLIER_CREATE', 'Create new suppliers', 'SUPPLIER', TRUE, 'SYSTEM'),
('SUPPLIER_VIEW', 'View supplier records and ledgers', 'SUPPLIER', TRUE, 'SYSTEM'),
('SUPPLIER_UPDATE', 'Update supplier records', 'SUPPLIER', TRUE, 'SYSTEM'),
('SUPPLIER_DELETE', 'Delete supplier records', 'SUPPLIER', TRUE, 'SYSTEM'),

-- Vehicle Management
('VEHICLE_CREATE', 'Register new vehicles', 'VEHICLE', TRUE, 'SYSTEM'),
('VEHICLE_VIEW', 'View vehicle details and trips', 'VEHICLE', TRUE, 'SYSTEM'),
('VEHICLE_UPDATE', 'Update vehicle information', 'VEHICLE', TRUE, 'SYSTEM'),

-- Expenses
('EXPENSE_CREATE', 'Record business expenses', 'EXPENSE', TRUE, 'SYSTEM'),
('EXPENSE_VIEW', 'View expenses and category breakdowns', 'EXPENSE', TRUE, 'SYSTEM'),

-- Wastage & Breakage
('WASTAGE_CREATE', 'Record brick wastage and breakage', 'WASTAGE', TRUE, 'SYSTEM'),
('WASTAGE_VIEW', 'View wastage reports and metrics', 'WASTAGE', TRUE, 'SYSTEM'),

-- Reports & Dashboard
('REPORT_VIEW', 'Access all financial, inventory, and production reports', 'REPORT', TRUE, 'SYSTEM'),
('DASHBOARD_VIEW', 'View executive and operational dashboards', 'REPORT', TRUE, 'SYSTEM'),

-- System Administration
('DB_BACKUP', 'Admin: backup and restore the database', 'ADMIN', TRUE, 'SYSTEM');
