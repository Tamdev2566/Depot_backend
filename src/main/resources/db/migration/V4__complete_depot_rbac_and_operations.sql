-- V4: Complete Depot Operations, RBAC, Audit Logs, Bookings, Survey/MNR, Finance & Fixes

-- 1. Roles & Role Permissions
CREATE TABLE IF NOT EXISTS roles (
    role_id BIGSERIAL PRIMARY KEY,
    role_code VARCHAR(40) NOT NULL UNIQUE,
    role_name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    is_system BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS role_permissions (
    perm_id BIGSERIAL PRIMARY KEY,
    role_id BIGINT NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    module_key VARCHAR(50) NOT NULL,
    access_level VARCHAR(20) NOT NULL DEFAULT 'NONE',
    CONSTRAINT uq_role_module UNIQUE (role_id, module_key)
);

INSERT INTO roles (role_code, role_name, description, is_system) VALUES
('ADMIN', 'System Admin', 'Full access across all depot operations, approvals, finance, masters, and administration', TRUE),
('SUPERVISOR', 'Yard Supervisor', 'Full gate and yard operations; view-only on estimation, finance, and masters; no approvals or user management', TRUE),
('SURVEYOR', 'Surveyor', 'Inspection, survey, photos, and MNR estimation creation; view-only on gate, yard, and dashboard', TRUE),
('ACCOUNTS', 'Accounts', 'Full finance, invoicing, payments, credit notes, and limited customer/charge masters', TRUE)
ON CONFLICT (role_code) DO NOTHING;

-- Seed recommended Permission Matrix
INSERT INTO role_permissions (role_id, module_key, access_level)
SELECT r.role_id, v.mod_key, v.lvl
FROM roles r
JOIN (VALUES
    ('ADMIN', 'dashboard', 'FULL'),
    ('ADMIN', 'gateIn', 'FULL'),
    ('ADMIN', 'gateOut', 'FULL'),
    ('ADMIN', 'inventory', 'FULL'),
    ('ADMIN', 'survey', 'FULL'),
    ('ADMIN', 'estimation', 'FULL'),
    ('ADMIN', 'approval', 'FULL'),
    ('ADMIN', 'mnr', 'FULL'),
    ('ADMIN', 'invoice', 'FULL'),
    ('ADMIN', 'reports', 'FULL'),
    ('ADMIN', 'masters', 'FULL'),
    ('ADMIN', 'userManagement', 'FULL'),
    ('ADMIN', 'admin', 'FULL'),

    ('SUPERVISOR', 'dashboard', 'VIEW'),
    ('SUPERVISOR', 'gateIn', 'FULL'),
    ('SUPERVISOR', 'gateOut', 'FULL'),
    ('SUPERVISOR', 'inventory', 'FULL'),
    ('SUPERVISOR', 'survey', 'VIEW'),
    ('SUPERVISOR', 'estimation', 'VIEW'),
    ('SUPERVISOR', 'approval', 'NONE'),
    ('SUPERVISOR', 'mnr', 'FULL'),
    ('SUPERVISOR', 'invoice', 'VIEW'),
    ('SUPERVISOR', 'reports', 'VIEW'),
    ('SUPERVISOR', 'masters', 'VIEW'),
    ('SUPERVISOR', 'userManagement', 'NONE'),
    ('SUPERVISOR', 'admin', 'NONE'),

    ('SURVEYOR', 'dashboard', 'VIEW'),
    ('SURVEYOR', 'gateIn', 'VIEW'),
    ('SURVEYOR', 'gateOut', 'VIEW'),
    ('SURVEYOR', 'inventory', 'VIEW'),
    ('SURVEYOR', 'survey', 'FULL'),
    ('SURVEYOR', 'estimation', 'CREATE'),
    ('SURVEYOR', 'approval', 'NONE'),
    ('SURVEYOR', 'mnr', 'CREATE'),
    ('SURVEYOR', 'invoice', 'NONE'),
    ('SURVEYOR', 'reports', 'VIEW'),
    ('SURVEYOR', 'masters', 'NONE'),
    ('SURVEYOR', 'userManagement', 'NONE'),
    ('SURVEYOR', 'admin', 'NONE'),

    ('ACCOUNTS', 'dashboard', 'VIEW'),
    ('ACCOUNTS', 'gateIn', 'VIEW'),
    ('ACCOUNTS', 'gateOut', 'VIEW'),
    ('ACCOUNTS', 'inventory', 'VIEW'),
    ('ACCOUNTS', 'survey', 'NONE'),
    ('ACCOUNTS', 'estimation', 'VIEW'),
    ('ACCOUNTS', 'approval', 'NONE'),
    ('ACCOUNTS', 'mnr', 'VIEW'),
    ('ACCOUNTS', 'invoice', 'FULL'),
    ('ACCOUNTS', 'reports', 'VIEW'),
    ('ACCOUNTS', 'masters', 'LIMITED'),
    ('ACCOUNTS', 'userManagement', 'NONE'),
    ('ACCOUNTS', 'admin', 'NONE')
) AS v(rc, mod_key, lvl) ON r.role_code = v.rc
ON CONFLICT (role_id, module_key) DO NOTHING;

-- 2. Audit Logs
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id BIGSERIAL PRIMARY KEY,
    actor_username VARCHAR(120) NOT NULL,
    actor_role VARCHAR(80),
    module VARCHAR(60) NOT NULL,
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60),
    entity_id VARCHAR(60),
    summary TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at DESC);

-- 3. Transporter Masters
CREATE TABLE IF NOT EXISTS transporter_masters (
    transporter_id BIGSERIAL PRIMARY KEY,
    transporter_code VARCHAR(40) NOT NULL UNIQUE,
    transporter_name VARCHAR(150) NOT NULL,
    contact_person VARCHAR(100),
    phone VARCHAR(40),
    fleet_size INTEGER DEFAULT 10,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO transporter_masters (transporter_code, transporter_name, contact_person, phone, fleet_size) VALUES
('SVT', 'SVT Container Logistics', 'Ramesh Babu', '+91-9840112233', 28),
('SGM', 'SGM Freight Carriers', 'Senthil Kumar', '+91-9840223344', 18),
('SPEEDY', 'Speedy Transports Pvt Ltd', 'Arjun Nair', '+91-9840334455', 22),
('COASTAL', 'Coastal Haulers India', 'Prakash Rao', '+91-9840445566', 15)
ON CONFLICT (transporter_code) DO NOTHING;

-- 4. Bookings & Delivery Orders
CREATE TABLE IF NOT EXISTS depot_bookings (
    booking_id BIGSERIAL PRIMARY KEY,
    booking_number VARCHAR(60) NOT NULL UNIQUE,
    container_line VARCHAR(120) NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    size_type_code VARCHAR(30) NOT NULL,
    booked_qty INTEGER NOT NULL DEFAULT 1,
    released_qty INTEGER NOT NULL DEFAULT 0,
    valid_till DATE NOT NULL,
    stuffing_point VARCHAR(150),
    port_of_discharge VARCHAR(120),
    out_for VARCHAR(60) NOT NULL DEFAULT 'Export',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    remarks TEXT,
    created_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO depot_bookings (
    booking_number, container_line, customer_name, size_type_code, booked_qty, released_qty,
    valid_till, stuffing_point, port_of_discharge, out_for, status, remarks, created_by
) VALUES
('BK-TSN-200', 'MAERSK', 'Maersk Logistics Ltd.', '40HC', 4, 0, CURRENT_DATE + INTERVAL '14 days', 'Chennai CFS', 'Singapore', 'Export', 'OPEN', 'Priority export allocation', 'Admin User'),
('BK-TSN-201', 'HUB&LINKS', 'OFB Tech Pvt Ltd', '20GP', 3, 0, CURRENT_DATE + INTERVAL '10 days', 'Ennore ICD', 'Colombo', 'Export', 'OPEN', 'Dry cargo allocation', 'Admin User'),
('RO/MAA/25/12/00031', 'HUB&LINKS', 'Freshara Agro Exports', '20DC', 2, 1, CURRENT_DATE + INTERVAL '7 days', 'Chennai CFS', 'Jebel Ali', 'Export', 'PARTIAL', '1 unit already released', 'Admin User')
ON CONFLICT (booking_number) DO NOTHING;

CREATE TABLE IF NOT EXISTS depot_delivery_orders (
    do_id BIGSERIAL PRIMARY KEY,
    do_number VARCHAR(40) NOT NULL UNIQUE,
    booking_id BIGINT REFERENCES depot_bookings(booking_id),
    booking_number VARCHAR(60) NOT NULL,
    container_line VARCHAR(120) NOT NULL,
    party VARCHAR(150) NOT NULL,
    do_valid_till DATE NOT NULL,
    stuffing_point VARCHAR(150),
    port_of_discharge VARCHAR(120),
    out_for VARCHAR(60) NOT NULL DEFAULT 'Export',
    size_type_code VARCHAR(30) NOT NULL,
    qty INTEGER NOT NULL DEFAULT 1,
    released_qty INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 5. Yard Shifting, Hold History, Stock Reconciliation
CREATE TABLE IF NOT EXISTS yard_shift_logs (
    shift_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    from_slot VARCHAR(30) NOT NULL,
    to_slot VARCHAR(30) NOT NULL,
    reason VARCHAR(255),
    shifted_by VARCHAR(100),
    shifted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS container_hold_history (
    hold_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    action_type VARCHAR(20) NOT NULL,
    hold_type VARCHAR(40) NOT NULL DEFAULT 'DO_NOT_LIFT',
    reason TEXT NOT NULL,
    action_by VARCHAR(100),
    action_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO container_hold_history (gate_in_id, container_number, action_type, hold_type, reason, action_by)
SELECT g.dgi_id, g.dgi_con_number, 'HOLD', 'DAMAGE_HOLD', 'Heavy corner post damage - structural hold', 'Admin User'
FROM depot_gate_in g
WHERE g.dgi_con_number = 'APLU5544332'
AND NOT EXISTS (SELECT 1 FROM container_hold_history h WHERE h.gate_in_id = g.dgi_id);

CREATE TABLE IF NOT EXISTS stock_reconciliations (
    recon_id BIGSERIAL PRIMARY KEY,
    depot_name VARCHAR(150) NOT NULL,
    recon_date DATE NOT NULL DEFAULT CURRENT_DATE,
    system_count INTEGER NOT NULL,
    physical_count INTEGER NOT NULL,
    variance INTEGER NOT NULL,
    notes TEXT,
    reconciled_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. Survey & Damage Inspection + Container Photos
CREATE TABLE IF NOT EXISTS container_surveys (
    survey_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    surveyor_name VARCHAR(100) NOT NULL,
    survey_date DATE NOT NULL DEFAULT CURRENT_DATE,
    grade VARCHAR(20) DEFAULT 'C/W',
    damage_severity VARCHAR(30) DEFAULT 'NODMG',
    cleaning_required BOOLEAN NOT NULL DEFAULT FALSE,
    structural_ok BOOLEAN NOT NULL DEFAULT TRUE,
    findings TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS container_photos (
    photo_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    stage VARCHAR(30) NOT NULL DEFAULT 'SURVEY',
    file_name VARCHAR(150) NOT NULL,
    caption VARCHAR(255),
    image_data TEXT NOT NULL,
    uploaded_by VARCHAR(100),
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 7. MNR Revisions, Work Orders, Washings, Quality Checks
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS revision_no INTEGER NOT NULL DEFAULT 1;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS revision_reason TEXT;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS rejected_reason TEXT;

-- Fix Bug 4: Ensure all 3 UNDER_ESTIMATION containers have matching estimation records
INSERT INTO depot_estimations (
    estimate_no, gate_in_id, container_number, size_type, line_name, in_date_time,
    in_party, in_grade, in_damage, container_status, workflow_status,
    user_cost, owner_cost, xdmg_cost, cleaning_cost, total_amount, remarks
)
SELECT
    'EST-2026-003', g.dgi_id, g.dgi_con_number, g.dgi_con_size_code, g.dgi_line_name,
    TO_CHAR(g.dgi_date, 'DD-MM-YYYY') || ' ' || g.dgi_time,
    g.dgi_customer_name, g.dgi_grade, g.dgi_dmg_status_code, 'EST', 'SUBMITTED',
    130.00, 0.00, 0.00, 0.00, 130.00, 'Bottom side rail repair pending approval'
FROM depot_gate_in g WHERE g.dgi_con_number = 'WGLU9988776'
ON CONFLICT (estimate_no) DO NOTHING;

INSERT INTO depot_estimation_items (estimation_id, com, rpr, loc, dmg, lng, wdh, qty, mhr, lct, mct, tot, rp, remarks)
SELECT e.est_id, 'WWW', 'PA', 'DB', 'DT', 5, 2, 1, 1.00, 50.00, 80.00, 130.00, 'U', 'Bottom rail dent patch'
FROM depot_estimations e WHERE e.estimate_no = 'EST-2026-003'
AND NOT EXISTS (SELECT 1 FROM depot_estimation_items i WHERE i.estimation_id = e.est_id);

CREATE TABLE IF NOT EXISTS mnr_work_orders (
    wo_id BIGSERIAL PRIMARY KEY,
    wo_number VARCHAR(40) NOT NULL UNIQUE,
    estimation_id BIGINT NOT NULL REFERENCES depot_estimations(est_id) ON DELETE CASCADE,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    assigned_to VARCHAR(100) NOT NULL,
    bay_location VARCHAR(40) DEFAULT 'MNR-BAY-1',
    target_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    completion_notes TEXT,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS container_washings (
    wash_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    wash_type VARCHAR(40) NOT NULL DEFAULT 'HIGH_PRESSURE',
    cost NUMERIC(12, 2) NOT NULL DEFAULT 65.00,
    performed_by VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    remarks TEXT,
    washed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS mnr_quality_checks (
    qc_id BIGSERIAL PRIMARY KEY,
    work_order_id BIGINT REFERENCES mnr_work_orders(wo_id) ON DELETE SET NULL,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    inspector_name VARCHAR(100) NOT NULL,
    structural_pass BOOLEAN NOT NULL DEFAULT TRUE,
    watertight_pass BOOLEAN NOT NULL DEFAULT TRUE,
    door_seal_pass BOOLEAN NOT NULL DEFAULT TRUE,
    floor_pass BOOLEAN NOT NULL DEFAULT TRUE,
    result VARCHAR(30) NOT NULL DEFAULT 'PASSED',
    remarks TEXT,
    checked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 8. Finance Expansion (Storage, Payments, Credit Notes)
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS paid_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS balance_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS free_days INTEGER NOT NULL DEFAULT 0;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS chargeable_days INTEGER NOT NULL DEFAULT 0;

UPDATE depot_invoices
SET paid_amount = CASE WHEN status = 'PAID' THEN grand_total ELSE 0.00 END,
    balance_amount = CASE WHEN status = 'PAID' THEN 0.00 ELSE grand_total END
WHERE paid_amount = 0.00 AND balance_amount = 0.00 AND grand_total > 0;

CREATE TABLE IF NOT EXISTS payment_receipts (
    receipt_id BIGSERIAL PRIMARY KEY,
    receipt_no VARCHAR(40) NOT NULL UNIQUE,
    invoice_id BIGINT NOT NULL REFERENCES depot_invoices(invoice_id) ON DELETE CASCADE,
    invoice_no VARCHAR(40) NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    payment_method VARCHAR(40) NOT NULL DEFAULT 'NEFT',
    reference_no VARCHAR(80),
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    remarks TEXT,
    received_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS credit_notes (
    credit_note_id BIGSERIAL PRIMARY KEY,
    credit_note_no VARCHAR(40) NOT NULL UNIQUE,
    invoice_id BIGINT REFERENCES depot_invoices(invoice_id) ON DELETE SET NULL,
    invoice_no VARCHAR(40),
    customer_name VARCHAR(150) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    issued_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 9. System Settings & Notifications
CREATE TABLE IF NOT EXISTS system_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    description VARCHAR(255)
);

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('COMPANY_NAME', 'TSN Enterprises Pvt Ltd', 'Legal company name displayed on passes and invoices'),
('DEFAULT_FREE_DAYS', '5', 'Default free storage days after Gate-In before storage charges apply'),
('STORAGE_RATE_20FT', '12.00', 'Daily storage rate (USD) for 20ft containers'),
('STORAGE_RATE_40FT', '22.00', 'Daily storage rate (USD) for 40ft containers'),
('STORAGE_RATE_45FT', '28.00', 'Daily storage rate (USD) for 45ft containers'),
('TEU_FACTOR_20FT', '1.00', 'TEU factor for 20ft containers'),
('TEU_FACTOR_40FT', '2.00', 'TEU factor for 40ft containers'),
('TEU_FACTOR_45FT', '2.25', 'TEU factor for 45ft containers'),
('DEFAULT_TAX_RATE', '10', 'Default GST/VAT tax percentage on invoices'),
('ALLOW_GATE_OUT_UNPAID', 'true', 'Allow Gate-Out if container has unpaid draft/issued invoice')
ON CONFLICT (setting_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS depot_notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    category VARCHAR(40) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'INFO',
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO depot_notifications (category, severity, title, message)
SELECT 'HOLD', 'WARNING', 'Do-Not-Lift Hold Active', 'Container APLU5544332 is under structural hold (Q-01-1).'
WHERE NOT EXISTS (SELECT 1 FROM depot_notifications);
