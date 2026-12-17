-- WGL Global Marine Container Depot Management Schema (PostgreSQL)

CREATE TABLE IF NOT EXISTS depot_masters (
    depot_id BIGSERIAL PRIMARY KEY,
    depot_code VARCHAR(30) NOT NULL UNIQUE,
    depot_name VARCHAR(150) NOT NULL,
    address VARCHAR(255),
    city VARCHAR(100),
    capacity INTEGER NOT NULL DEFAULT 250,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS app_users (
    user_id BIGSERIAL PRIMARY KEY,
    user_code VARCHAR(80) NOT NULL UNIQUE,
    user_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(60) NOT NULL DEFAULT 'Depot Operator',
    company_id BIGINT DEFAULT 1,
    company_name VARCHAR(150) DEFAULT 'WGL Global Marine Pvt Ltd',
    depot_id BIGINT REFERENCES depot_masters(depot_id),
    avatar VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS general_masters (
    gm_id BIGSERIAL PRIMARY KEY,
    gm_reference_code VARCHAR(80) NOT NULL,
    gm_code VARCHAR(50) NOT NULL,
    gm_name VARCHAR(150) NOT NULL,
    gm_description VARCHAR(255),
    sort_order INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_gm_ref_code UNIQUE (gm_reference_code, gm_code)
);

CREATE INDEX IF NOT EXISTS idx_gm_ref ON general_masters(gm_reference_code);

CREATE TABLE IF NOT EXISTS customer_masters (
    customer_id BIGSERIAL PRIMARY KEY,
    account_id VARCHAR(40) NOT NULL UNIQUE,
    customer_code VARCHAR(40) NOT NULL UNIQUE,
    customer_name VARCHAR(150) NOT NULL,
    customer_type VARCHAR(40) NOT NULL DEFAULT 'LINE',
    credit_term VARCHAR(50) DEFAULT '30 Days',
    tax_id VARCHAR(60),
    email VARCHAR(150),
    phone VARCHAR(40),
    address VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS charge_code_masters (
    charge_id BIGSERIAL PRIMARY KEY,
    charge_code VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(200) NOT NULL,
    default_rate NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(10) NOT NULL DEFAULT 'USD',
    applicable_mode VARCHAR(30) NOT NULL DEFAULT 'BOTH',
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS mnr_component_masters (
    component_id BIGSERIAL PRIMARY KEY,
    component_code VARCHAR(20) NOT NULL UNIQUE,
    component_name VARCHAR(120) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS mnr_location_masters (
    location_id BIGSERIAL PRIMARY KEY,
    location_code VARCHAR(20) NOT NULL UNIQUE,
    location_name VARCHAR(120) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS mnr_damage_masters (
    damage_id BIGSERIAL PRIMARY KEY,
    damage_code VARCHAR(20) NOT NULL UNIQUE,
    damage_name VARCHAR(120) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS mnr_repair_masters (
    repair_id BIGSERIAL PRIMARY KEY,
    repair_code VARCHAR(20) NOT NULL UNIQUE,
    repair_name VARCHAR(120) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS mnr_tariff_masters (
    tariff_id BIGSERIAL PRIMARY KEY,
    component_code VARCHAR(20) NOT NULL,
    repair_code VARCHAR(20) NOT NULL,
    size_code VARCHAR(20) NOT NULL DEFAULT 'ALL',
    std_mhr NUMERIC(8, 2) NOT NULL DEFAULT 1.00,
    labor_cost NUMERIC(12, 2) NOT NULL DEFAULT 50.00,
    material_cost NUMERIC(12, 2) NOT NULL DEFAULT 50.00,
    default_rp VARCHAR(10) NOT NULL DEFAULT 'U',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_mnr_tariff UNIQUE (component_code, repair_code, size_code)
);

CREATE TABLE IF NOT EXISTS depot_gate_in (
    dgi_id BIGSERIAL PRIMARY KEY,
    dgi_serial_no VARCHAR(40) NOT NULL UNIQUE,
    dgi_eir_number VARCHAR(40) NOT NULL UNIQUE,
    dgi_dp_id BIGINT REFERENCES depot_masters(depot_id),
    dgi_depot_name VARCHAR(150),
    dgi_date DATE NOT NULL,
    dgi_time VARCHAR(10) NOT NULL DEFAULT '09:00',
    dgi_con_number VARCHAR(20) NOT NULL,
    dgi_con_size BIGINT REFERENCES general_masters(gm_id),
    dgi_con_size_code VARCHAR(30) NOT NULL,
    dgi_move_id BIGINT REFERENCES general_masters(gm_id),
    dgi_move_code VARCHAR(30) NOT NULL,
    dgi_bkg_number VARCHAR(60) NOT NULL,
    dgi_dmg_status BIGINT REFERENCES general_masters(gm_id),
    dgi_dmg_status_code VARCHAR(30) NOT NULL,
    dgi_do_not_lift BOOLEAN NOT NULL DEFAULT FALSE,
    dgi_gross_wgt NUMERIC(12, 2) DEFAULT 0,
    dgi_tare_wgt NUMERIC(12, 2) DEFAULT 0,
    dgi_payload NUMERIC(12, 2) DEFAULT 0,
    dgi_grade VARCHAR(20) DEFAULT 'C/W',
    dgi_line_name VARCHAR(120) DEFAULT 'HUB&LINKS',
    dgi_customer_name VARCHAR(150) DEFAULT 'OFB TECH',
    dgi_vehicle_no VARCHAR(40) DEFAULT 'TN04AS5762',
    dgi_driver_name VARCHAR(100) DEFAULT 'Depot Driver',
    dgi_transporter VARCHAR(120) DEFAULT 'SVT',
    dgi_seal_no VARCHAR(50),
    dgi_yard_slot VARCHAR(30) DEFAULT 'A-01-1',
    dgi_status VARCHAR(40) NOT NULL DEFAULT 'IN_YARD',
    dgi_remarks TEXT,
    dgi_created_by BIGINT,
    dgi_created_by_name VARCHAR(120),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_dgi_container ON depot_gate_in(dgi_con_number);
CREATE INDEX IF NOT EXISTS idx_dgi_status ON depot_gate_in(dgi_status);
CREATE INDEX IF NOT EXISTS idx_dgi_date ON depot_gate_in(dgi_date);

CREATE TABLE IF NOT EXISTS depot_estimations (
    est_id BIGSERIAL PRIMARY KEY,
    estimate_no VARCHAR(40) NOT NULL UNIQUE,
    gate_in_id BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number VARCHAR(20) NOT NULL,
    size_type VARCHAR(30) NOT NULL,
    line_name VARCHAR(120),
    in_date_time VARCHAR(40),
    in_party VARCHAR(150),
    in_grade VARCHAR(30),
    in_damage VARCHAR(30),
    container_status VARCHAR(20) NOT NULL DEFAULT 'AV',
    workflow_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    user_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    owner_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    xdmg_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    cleaning_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    remarks TEXT,
    approved_by VARCHAR(100),
    approved_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS depot_estimation_items (
    item_id BIGSERIAL PRIMARY KEY,
    estimation_id BIGINT NOT NULL REFERENCES depot_estimations(est_id) ON DELETE CASCADE,
    com VARCHAR(20) NOT NULL,
    rpr VARCHAR(20) NOT NULL,
    loc VARCHAR(20) NOT NULL,
    dmg VARCHAR(20) DEFAULT 'DT',
    lng NUMERIC(8, 2) NOT NULL DEFAULT 0,
    wdh NUMERIC(8, 2) NOT NULL DEFAULT 0,
    qty INTEGER NOT NULL DEFAULT 1,
    mhr NUMERIC(8, 2) NOT NULL DEFAULT 0,
    lct NUMERIC(12, 2) NOT NULL DEFAULT 0,
    mct NUMERIC(12, 2) NOT NULL DEFAULT 0,
    tot NUMERIC(12, 2) NOT NULL DEFAULT 0,
    rp VARCHAR(10) NOT NULL DEFAULT 'U',
    remarks VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS depot_gate_out (
    dgo_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT REFERENCES depot_gate_in(dgi_id),
    dgo_do_number VARCHAR(40) NOT NULL UNIQUE,
    dgo_eir_number VARCHAR(40) NOT NULL UNIQUE,
    dgo_booking_number VARCHAR(60),
    dgo_container_line VARCHAR(120),
    dgo_party VARCHAR(150),
    dgo_do_valid_till DATE,
    dgo_stuffing_point VARCHAR(150),
    dgo_port_of_discharge VARCHAR(120),
    dgo_out_for VARCHAR(60),
    dgo_size_type_id BIGINT,
    dgo_size_type_code VARCHAR(30),
    dgo_qty INTEGER DEFAULT 1,
    dgo_container_number VARCHAR(20) NOT NULL,
    dgo_seal_number VARCHAR(60),
    dgo_container_type VARCHAR(60),
    dgo_truck_number VARCHAR(40),
    dgo_driver_name VARCHAR(100),
    dgo_transporter VARCHAR(120),
    dgo_depot_id BIGINT REFERENCES depot_masters(depot_id),
    dgo_depot_name VARCHAR(150),
    dgo_out_date_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    dgo_checked_by VARCHAR(100) NOT NULL,
    dgo_remarks TEXT,
    dgo_created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_dgo_container ON depot_gate_out(dgo_container_number);
CREATE INDEX IF NOT EXISTS idx_dgo_out_time ON depot_gate_out(dgo_out_date_time);

CREATE TABLE IF NOT EXISTS depot_invoices (
    invoice_id BIGSERIAL PRIMARY KEY,
    invoice_no VARCHAR(40) NOT NULL UNIQUE,
    mode VARCHAR(20) NOT NULL DEFAULT 'Gate-In',
    depot_id BIGINT REFERENCES depot_masters(depot_id),
    depot_name VARCHAR(150),
    invoice_date DATE NOT NULL,
    invoice_time VARCHAR(10),
    booking_no VARCHAR(60),
    customer_id BIGINT REFERENCES customer_masters(customer_id),
    customer_name VARCHAR(150) NOT NULL,
    account_id VARCHAR(40),
    credit_term VARCHAR(50),
    tax_id VARCHAR(60),
    reference_no VARCHAR(60),
    container_no VARCHAR(20) NOT NULL,
    iso_code VARCHAR(20),
    container_size VARCHAR(20),
    container_status VARCHAR(30),
    seal_no VARCHAR(50),
    truck_no VARCHAR(40),
    transporter VARCHAR(120),
    container_condition VARCHAR(40),
    subtotal NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    tax_rate NUMERIC(5, 2) NOT NULL DEFAULT 10.00,
    tax_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    grand_total NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    remarks TEXT,
    paid_at TIMESTAMP,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS depot_invoice_charges (
    charge_line_id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL REFERENCES depot_invoices(invoice_id) ON DELETE CASCADE,
    charge_code VARCHAR(40),
    description VARCHAR(200) NOT NULL,
    qty NUMERIC(10, 2) NOT NULL DEFAULT 1,
    rate NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(10) NOT NULL DEFAULT 'USD',
    amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00
);

CREATE TABLE IF NOT EXISTS depot_movement_logs (
    log_id BIGSERIAL PRIMARY KEY,
    gate_in_id BIGINT REFERENCES depot_gate_in(dgi_id) ON DELETE SET NULL,
    gate_out_id BIGINT REFERENCES depot_gate_out(dgo_id) ON DELETE SET NULL,
    depot_name VARCHAR(150) NOT NULL,
    gate_type VARCHAR(10) NOT NULL,
    truck_number VARCHAR(40),
    container_number VARCHAR(20) NOT NULL,
    iso_type VARCHAR(30),
    driver_name VARCHAR(100),
    movement_date DATE NOT NULL,
    movement_time VARCHAR(10) NOT NULL,
    eir_number VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Completed',
    seal_number VARCHAR(60),
    booking_number VARCHAR(60),
    line_name VARCHAR(120),
    party_name VARCHAR(150),
    remarks TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_mov_date ON depot_movement_logs(movement_date);
CREATE INDEX IF NOT EXISTS idx_mov_type ON depot_movement_logs(gate_type);
