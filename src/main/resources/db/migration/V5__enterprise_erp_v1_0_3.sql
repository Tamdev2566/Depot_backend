-- TSN Enterprises Container Depot Management System V1.0.3 Enterprise Upgrade Migration
-- Backward-compatible, preserves all existing records, adds concurrency constraints, lifecycle entities, masters, granular RBAC, and EDI

-- 1. Permanent Container Master & Per-Visit Lifecycle Tables (Section 4 & 18)
CREATE TABLE IF NOT EXISTS containers (
    container_id        BIGSERIAL PRIMARY KEY,
    container_number    VARCHAR(20) NOT NULL UNIQUE,
    iso_size_type       VARCHAR(30) NOT NULL,
    container_size      VARCHAR(10) NOT NULL DEFAULT '20FT',
    container_type      VARCHAR(20) NOT NULL DEFAULT 'GP',
    ownership_type      VARCHAR(30) NOT NULL DEFAULT 'COC',
    mfg_year            INTEGER,
    default_tare_wgt    NUMERIC(12, 2) NOT NULL DEFAULT 2250,
    max_gross_wgt       NUMERIC(12, 2) NOT NULL DEFAULT 30480,
    current_grade       VARCHAR(20) NOT NULL DEFAULT 'C/W',
    owner_line          VARCHAR(120),
    current_visit_id    BIGINT,
    current_gate_in_id  BIGINT,
    current_status      VARCHAR(40) NOT NULL DEFAULT 'OUTSIDE',
    total_visits        INTEGER NOT NULL DEFAULT 0,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS container_visits (
    visit_id            BIGSERIAL PRIMARY KEY,
    visit_number        VARCHAR(40) NOT NULL UNIQUE,
    container_id        BIGINT REFERENCES containers(container_id),
    gate_in_id          BIGINT REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    gate_out_id         BIGINT,
    container_number    VARCHAR(20) NOT NULL,
    depot_id            BIGINT,
    depot_name          VARCHAR(150),
    visit_status        VARCHAR(40) NOT NULL DEFAULT 'IN_YARD',
    physical_condition  VARCHAR(40) NOT NULL DEFAULT 'PENDING_INSPECTION',
    repair_status       VARCHAR(40) NOT NULL DEFAULT 'NONE',
    allocation_status   VARCHAR(30) NOT NULL DEFAULT 'UNALLOCATED',
    financial_status    VARCHAR(30) NOT NULL DEFAULT 'UNBILLED',
    hold_count          INTEGER NOT NULL DEFAULT 0,
    gate_in_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    gate_out_at         TIMESTAMP,
    created_by          VARCHAR(120),
    updated_by          VARCHAR(120),
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_visits_container ON container_visits(container_number, visit_id DESC);
CREATE INDEX IF NOT EXISTS idx_visits_gate_in ON container_visits(gate_in_id);

-- 2. Extend depot_gate_in with Container Master Link, Visit Link & Transport/ISO Override Fields (Section 2)
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS container_id BIGINT;
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS visit_id BIGINT;
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS ownership_type VARCHAR(30) NOT NULL DEFAULT 'COC';
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS mfg_year INTEGER;
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS container_size VARCHAR(10);
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS container_type VARCHAR(20);
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS trailer_no VARCHAR(40);
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS driver_phone VARCHAR(30);
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS gate_operator VARCHAR(120);
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS non_iso_override BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS non_iso_reason TEXT;
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS weight_unit VARCHAR(10) NOT NULL DEFAULT 'KG';
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS survey_status VARCHAR(30) NOT NULL DEFAULT 'PENDING_SURVEY';
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS qc_approved BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE depot_gate_in ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

UPDATE depot_gate_in
SET container_size = CASE
        WHEN UPPER(dgi_con_size_code) LIKE '45%' THEN '45FT'
        WHEN UPPER(dgi_con_size_code) LIKE '40%' THEN '40FT'
        ELSE '20FT'
    END,
    container_type = CASE
        WHEN LENGTH(TRIM(dgi_con_size_code)) >= 4 THEN UPPER(SUBSTRING(TRIM(dgi_con_size_code), 3, 4))
        ELSE 'GP'
    END,
    trailer_no = COALESCE(trailer_no, dgi_vehicle_no),
    gate_operator = COALESCE(gate_operator, dgi_created_by_name, 'System'),
    survey_status = CASE
        WHEN dgi_status IN ('IN_YARD', 'GATE_OUT', 'REPAIRED') THEN 'COMPLETED'
        WHEN dgi_status IN ('UNDER_ESTIMATION', 'UNDER_REPAIR') THEN 'DAMAGED'
        WHEN dgi_status = 'DO_NOT_LIFT' THEN 'HOLD'
        ELSE 'PENDING_SURVEY'
    END,
    qc_approved = CASE WHEN dgi_status IN ('IN_YARD', 'GATE_OUT', 'REPAIRED') THEN TRUE ELSE FALSE END
WHERE container_size IS NULL OR container_type IS NULL;

-- Backfill containers from existing depot_gate_in rows
INSERT INTO containers (
    container_number, iso_size_type, container_size, container_type, ownership_type,
    default_tare_wgt, max_gross_wgt, current_grade, owner_line, current_gate_in_id, current_status, total_visits
)
SELECT DISTINCT ON (UPPER(TRIM(dgi_con_number)))
    UPPER(TRIM(dgi_con_number)),
    dgi_con_size_code,
    COALESCE(container_size, '20FT'),
    COALESCE(container_type, 'GP'),
    COALESCE(ownership_type, 'COC'),
    COALESCE(dgi_tare_wgt, 2250),
    COALESCE(dgi_gross_wgt, 30480),
    COALESCE(dgi_grade, 'C/W'),
    dgi_line_name,
    dgi_id,
    CASE WHEN dgi_status = 'GATE_OUT' THEN 'OUTSIDE' ELSE dgi_status END,
    1
FROM depot_gate_in
ORDER BY UPPER(TRIM(dgi_con_number)), dgi_id DESC
ON CONFLICT (container_number) DO NOTHING;

-- Backfill visits per existing gate_in row
INSERT INTO container_visits (
    visit_number, container_id, gate_in_id, container_number, depot_id, depot_name,
    visit_status, physical_condition, repair_status, allocation_status, financial_status, hold_count, gate_in_at, created_by
)
SELECT
    'VIS-2026-' || LPAD(g.dgi_id::TEXT, 5, '0'),
    c.container_id,
    g.dgi_id,
    UPPER(TRIM(g.dgi_con_number)),
    g.dgi_dp_id,
    g.dgi_depot_name,
    CASE WHEN g.dgi_status = 'GATE_OUT' THEN 'GATED_OUT' ELSE 'IN_YARD' END,
    CASE
        WHEN g.dgi_status IN ('IN_YARD', 'GATE_OUT') THEN 'SOUND'
        WHEN g.dgi_status = 'REPAIRED' THEN 'REPAIRED'
        WHEN g.dgi_status IN ('UNDER_ESTIMATION', 'UNDER_REPAIR', 'DO_NOT_LIFT') THEN 'DAMAGED'
        ELSE 'PENDING_INSPECTION'
    END,
    CASE
        WHEN g.dgi_status = 'UNDER_ESTIMATION' THEN 'PENDING_ESTIMATION'
        WHEN g.dgi_status = 'UNDER_REPAIR' THEN 'UNDER_REPAIR'
        WHEN g.dgi_status = 'REPAIRED' THEN 'QC_PASSED'
        ELSE 'NONE'
    END,
    CASE WHEN g.dgi_status = 'GATE_OUT' THEN 'RELEASED' ELSE 'UNALLOCATED' END,
    'UNBILLED',
    CASE WHEN g.dgi_do_not_lift THEN 1 ELSE 0 END,
    COALESCE(g.created_at, CURRENT_TIMESTAMP),
    COALESCE(g.dgi_created_by_name, 'System')
FROM depot_gate_in g
JOIN containers c ON UPPER(TRIM(c.container_number)) = UPPER(TRIM(g.dgi_con_number))
WHERE NOT EXISTS (SELECT 1 FROM container_visits v WHERE v.gate_in_id = g.dgi_id);

UPDATE depot_gate_in g
SET container_id = v.container_id,
    visit_id = v.visit_id
FROM container_visits v
WHERE v.gate_in_id = g.dgi_id AND (g.container_id IS NULL OR g.visit_id IS NULL);

UPDATE containers c
SET current_visit_id = v.visit_id
FROM container_visits v
WHERE v.gate_in_id = c.current_gate_in_id AND c.current_visit_id IS NULL;

-- 3. Bookings, Amendments & Concurrency-Safe Container Allocations (Section 1)
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS container_size VARCHAR(10);
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS container_type VARCHAR(20);
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS required_grade VARCHAR(20) NOT NULL DEFAULT 'ANY';
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS booking_date DATE NOT NULL DEFAULT CURRENT_DATE;
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS depot_id BIGINT;
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS depot_name VARCHAR(150);
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS do_reference VARCHAR(60);
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS special_instructions TEXT;
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS reserved_qty INTEGER NOT NULL DEFAULT 0;
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS amended_reason TEXT;
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS updated_by VARCHAR(120);
ALTER TABLE depot_bookings ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

UPDATE depot_bookings b
SET container_size = CASE
        WHEN UPPER(b.size_type_code) LIKE '45%' THEN '45FT'
        WHEN UPPER(b.size_type_code) LIKE '40%' THEN '40FT'
        ELSE '20FT'
    END,
    container_type = CASE
        WHEN LENGTH(TRIM(b.size_type_code)) >= 4 THEN UPPER(SUBSTRING(TRIM(b.size_type_code), 3, 4))
        ELSE 'GP'
    END,
    depot_id = COALESCE(b.depot_id, (SELECT depot_id FROM depot_masters WHERE depot_code = 'NPLH' LIMIT 1)),
    depot_name = COALESCE(b.depot_name, (SELECT depot_name FROM depot_masters WHERE depot_code = 'NPLH' LIMIT 1)),
    status = CASE WHEN b.status = 'PARTIAL' THEN 'PARTIALLY_RELEASED' ELSE b.status END
WHERE b.container_size IS NULL OR b.depot_name IS NULL OR b.status = 'PARTIAL';

CREATE TABLE IF NOT EXISTS booking_amendments (
    amendment_id      BIGSERIAL PRIMARY KEY,
    booking_id        BIGINT NOT NULL REFERENCES depot_bookings(booking_id) ON DELETE CASCADE,
    booking_number    VARCHAR(60) NOT NULL,
    previous_snapshot TEXT NOT NULL,
    new_snapshot      TEXT NOT NULL,
    reason            TEXT NOT NULL,
    amended_by        VARCHAR(120),
    amended_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS container_allocations (
    allocation_id     BIGSERIAL PRIMARY KEY,
    allocation_no     VARCHAR(40) NOT NULL UNIQUE,
    booking_id        BIGINT NOT NULL REFERENCES depot_bookings(booking_id) ON DELETE CASCADE,
    booking_number    VARCHAR(60) NOT NULL,
    gate_in_id        BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number  VARCHAR(20) NOT NULL,
    status            VARCHAR(30) NOT NULL DEFAULT 'RESERVED',
    expires_at        TIMESTAMP,
    cancel_reason     TEXT,
    allocated_by      VARCHAR(120),
    allocated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    released_at       TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_active_container_allocation
    ON container_allocations(gate_in_id)
    WHERE status = 'RESERVED';

-- 4. Extend depot_gate_out (Section 3)
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS allocation_id BIGINT;
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS visit_id BIGINT;
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS driver_phone VARCHAR(30);
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS trailer_no VARCHAR(40);
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS financial_clearance_status VARCHAR(30) NOT NULL DEFAULT 'CLEARED';
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS condition_verified BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS release_authorized_by VARCHAR(120);
ALTER TABLE depot_gate_out ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- 5. Interactive Hierarchical Yard Management (Depot-Zone-Block-Bay-Row-Tier - Section 5)
CREATE TABLE IF NOT EXISTS yard_blocks (
    block_id        BIGSERIAL PRIMARY KEY,
    depot_id        BIGINT NOT NULL REFERENCES depot_masters(depot_id),
    depot_code      VARCHAR(20) NOT NULL,
    zone_code       VARCHAR(10) NOT NULL,
    block_code      VARCHAR(10) NOT NULL,
    max_bays        INTEGER NOT NULL DEFAULT 6,
    max_rows        INTEGER NOT NULL DEFAULT 4,
    max_tiers       INTEGER NOT NULL DEFAULT 3,
    allowed_line    VARCHAR(120),
    allowed_size    VARCHAR(20),
    reefer_enabled  BOOLEAN NOT NULL DEFAULT FALSE,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE(depot_id, zone_code, block_code)
);

CREATE TABLE IF NOT EXISTS yard_slots (
    slot_id                BIGSERIAL PRIMARY KEY,
    block_id               BIGINT REFERENCES yard_blocks(block_id),
    depot_id               BIGINT NOT NULL REFERENCES depot_masters(depot_id),
    depot_code             VARCHAR(20) NOT NULL,
    zone_code              VARCHAR(10) NOT NULL,
    block_code             VARCHAR(10) NOT NULL,
    bay_no                 VARCHAR(4) NOT NULL,
    row_no                 VARCHAR(4) NOT NULL,
    tier_no                VARCHAR(4) NOT NULL,
    slot_code              VARCHAR(40) NOT NULL UNIQUE,
    short_code             VARCHAR(30),
    reefer_plug            BOOLEAN NOT NULL DEFAULT FALSE,
    preferred_line         VARCHAR(120),
    allowed_size           VARCHAR(20) NOT NULL DEFAULT 'ANY',
    occupied_gate_in_id    BIGINT,
    occupied_container_no  VARCHAR(20),
    is_active              BOOLEAN NOT NULL DEFAULT TRUE
);

ALTER TABLE yard_shift_logs ADD COLUMN IF NOT EXISTS depot_id BIGINT;
ALTER TABLE yard_shift_logs ADD COLUMN IF NOT EXISTS previous_slot VARCHAR(40);
ALTER TABLE yard_shift_logs ADD COLUMN IF NOT EXISTS new_slot VARCHAR(40);

-- Seed blocks & slots for active depots cleanly
INSERT INTO yard_blocks (depot_id, depot_code, zone_code, block_code, max_bays, max_rows, max_tiers, allowed_line, allowed_size, reefer_enabled)
SELECT d.depot_id, d.depot_code, z.zone_code, z.block_code, 4, 3, 2, z.allowed_line, z.allowed_size, z.reefer_enabled
FROM depot_masters d
CROSS JOIN (
    VALUES
        ('A', '01', 'HUB&LINKS', 'ANY', FALSE),
        ('A', '02', 'MAERSK', 'ANY', FALSE),
        ('B', '01', NULL, '20FT', FALSE),
        ('R', '01', NULL, 'ANY', TRUE)
) AS z(zone_code, block_code, allowed_line, allowed_size, reefer_enabled)
ON CONFLICT (depot_id, zone_code, block_code) DO NOTHING;

INSERT INTO yard_slots (block_id, depot_id, depot_code, zone_code, block_code, bay_no, row_no, tier_no, slot_code, short_code, reefer_plug, preferred_line, allowed_size)
SELECT
    b.block_id,
    b.depot_id,
    b.depot_code,
    b.zone_code,
    b.block_code,
    LPAD(bay.n::TEXT, 2, '0'),
    LPAD(rw.n::TEXT, 2, '0'),
    LPAD(tr.n::TEXT, 2, '0'),
    b.depot_code || '-' || b.zone_code || '-' || b.block_code || '-' || LPAD(bay.n::TEXT, 2, '0') || '-' || LPAD(rw.n::TEXT, 2, '0') || '-' || LPAD(tr.n::TEXT, 2, '0'),
    b.zone_code || '-' || LPAD(bay.n::TEXT, 2, '0') || '-' || rw.n::TEXT,
    b.reefer_enabled,
    b.allowed_line,
    COALESCE(b.allowed_size, 'ANY')
FROM yard_blocks b
CROSS JOIN generate_series(1, 3) AS bay(n)
CROSS JOIN generate_series(1, 2) AS rw(n)
CROSS JOIN generate_series(1, 2) AS tr(n)
ON CONFLICT (slot_code) DO NOTHING;

-- 6. Survey Damage Items & Photo Links (Section 6)
ALTER TABLE container_surveys ADD COLUMN IF NOT EXISTS survey_number VARCHAR(40);
ALTER TABLE container_surveys ADD COLUMN IF NOT EXISTS size_type VARCHAR(30);
ALTER TABLE container_surveys ADD COLUMN IF NOT EXISTS line_name VARCHAR(120);
ALTER TABLE container_surveys ADD COLUMN IF NOT EXISTS customer_name VARCHAR(150);
ALTER TABLE container_surveys ADD COLUMN IF NOT EXISTS workflow_outcome VARCHAR(40);

UPDATE container_surveys
SET survey_number = COALESCE(survey_number, 'SRV-2026-' || LPAD(survey_id::TEXT, 5, '0'))
WHERE survey_number IS NULL;

CREATE TABLE IF NOT EXISTS survey_damage_items (
    damage_item_id  BIGSERIAL PRIMARY KEY,
    survey_id       BIGINT NOT NULL REFERENCES container_surveys(survey_id) ON DELETE CASCADE,
    component_code  VARCHAR(30) NOT NULL,
    damage_code     VARCHAR(30) NOT NULL,
    location_code   VARCHAR(30) NOT NULL,
    panel_area      VARCHAR(30) DEFAULT 'FRONT',
    repair_method   VARCHAR(30),
    length_val      NUMERIC(10, 2) DEFAULT 0,
    width_val       NUMERIC(10, 2) DEFAULT 0,
    qty             INTEGER NOT NULL DEFAULT 1,
    measure_unit    VARCHAR(20) DEFAULT 'CM',
    severity        VARCHAR(30) DEFAULT 'MINOR',
    responsibility  VARCHAR(20) DEFAULT 'USER',
    repair_required BOOLEAN NOT NULL DEFAULT TRUE,
    remarks         TEXT
);

ALTER TABLE container_photos ADD COLUMN IF NOT EXISTS survey_id BIGINT;
ALTER TABLE container_photos ADD COLUMN IF NOT EXISTS damage_item_id BIGINT;
ALTER TABLE container_photos ADD COLUMN IF NOT EXISTS work_order_id BIGINT;
ALTER TABLE container_photos ADD COLUMN IF NOT EXISTS captured_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP;

-- 7. M&R Workflow Extensions (Section 7)
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS tax_rate NUMERIC(6, 2) NOT NULL DEFAULT 0;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS tax_amount NUMERIC(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS additional_charges NUMERIC(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS submitted_by VARCHAR(120);
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMP;
ALTER TABLE depot_estimations ADD COLUMN IF NOT EXISTS billed_invoice_no VARCHAR(60);

ALTER TABLE depot_estimation_items ADD COLUMN IF NOT EXISTS line_status VARCHAR(30) NOT NULL DEFAULT 'PENDING';
ALTER TABLE depot_estimation_items ADD COLUMN IF NOT EXISTS unit_basis VARCHAR(20) NOT NULL DEFAULT 'PER_ITEM';
ALTER TABLE depot_estimation_items ADD COLUMN IF NOT EXISTS approved_amount NUMERIC(12, 2);

CREATE TABLE IF NOT EXISTS estimate_revisions (
    rev_id         BIGSERIAL PRIMARY KEY,
    estimation_id  BIGINT NOT NULL REFERENCES depot_estimations(est_id) ON DELETE CASCADE,
    revision_no    INTEGER NOT NULL,
    snapshot_json  TEXT NOT NULL,
    total_amount   NUMERIC(12, 2) NOT NULL DEFAULT 0,
    reason         TEXT,
    changed_by     VARCHAR(120),
    changed_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE mnr_work_orders ADD COLUMN IF NOT EXISTS scheduled_start DATE;
ALTER TABLE mnr_work_orders ADD COLUMN IF NOT EXISTS material_usage TEXT;
ALTER TABLE mnr_work_orders ADD COLUMN IF NOT EXISTS actual_labor_hours NUMERIC(8, 2) DEFAULT 0;
ALTER TABLE mnr_work_orders ADD COLUMN IF NOT EXISTS progress_percent INTEGER NOT NULL DEFAULT 0;
ALTER TABLE mnr_work_orders ADD COLUMN IF NOT EXISTS qc_remarks TEXT;

ALTER TABLE mnr_quality_checks ADD COLUMN IF NOT EXISTS rework_required BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE mnr_quality_checks ADD COLUMN IF NOT EXISTS failure_remarks TEXT;

-- 8. Multi-Simultaneous Container Hold Management (Section 8)
CREATE TABLE IF NOT EXISTS container_holds (
    hold_record_id      BIGSERIAL PRIMARY KEY,
    hold_ref_no         VARCHAR(40) NOT NULL UNIQUE,
    gate_in_id          BIGINT NOT NULL REFERENCES depot_gate_in(dgi_id) ON DELETE CASCADE,
    container_number    VARCHAR(20) NOT NULL,
    hold_type           VARCHAR(50) NOT NULL,
    reason              TEXT NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    applied_by          VARCHAR(120),
    applied_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    supporting_doc_name VARCHAR(255),
    supporting_doc_data TEXT,
    release_authority   VARCHAR(60) DEFAULT 'System Admin',
    released_by         VARCHAR(120),
    released_at         TIMESTAMP,
    release_remarks     TEXT
);

CREATE INDEX IF NOT EXISTS idx_container_holds_active ON container_holds(gate_in_id, status);

INSERT INTO container_holds (
    hold_ref_no, gate_in_id, container_number, hold_type, reason, status, applied_by, release_authority
)
SELECT
    'HLD-2026-' || LPAD(g.dgi_id::TEXT, 4, '0'),
    g.dgi_id,
    g.dgi_con_number,
    'DO_NOT_LIFT',
    COALESCE(NULLIF(TRIM(g.dgi_remarks), ''), 'Initial structural / operational Do Not Lift hold'),
    'ACTIVE',
    COALESCE(g.dgi_created_by_name, 'System'),
    'System Admin'
FROM depot_gate_in g
WHERE g.dgi_do_not_lift = TRUE
  AND g.dgi_status <> 'GATE_OUT'
  AND NOT EXISTS (SELECT 1 FROM container_holds h WHERE h.gate_in_id = g.dgi_id AND h.status = 'ACTIVE');

-- 9. Finance, Storage Slabs, Payment Allocations & Debit Notes (Section 9)
CREATE TABLE IF NOT EXISTS storage_tariffs (
    tariff_id            BIGSERIAL PRIMARY KEY,
    tariff_name          VARCHAR(120) NOT NULL,
    customer_name        VARCHAR(150),
    shipping_line        VARCHAR(120),
    container_size       VARCHAR(20) NOT NULL DEFAULT 'ALL',
    container_type       VARCHAR(20) NOT NULL DEFAULT 'ALL',
    free_days            INTEGER NOT NULL DEFAULT 5,
    day_from             INTEGER NOT NULL,
    day_to               INTEGER,
    daily_rate           NUMERIC(12, 2) NOT NULL,
    currency             VARCHAR(10) NOT NULL DEFAULT 'INR',
    effective_from       DATE NOT NULL DEFAULT CURRENT_DATE,
    effective_to         DATE,
    include_gate_in_day  BOOLEAN NOT NULL DEFAULT TRUE,
    include_gate_out_day BOOLEAN NOT NULL DEFAULT TRUE,
    exclude_weekends     BOOLEAN NOT NULL DEFAULT FALSE,
    is_active            BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO storage_tariffs (tariff_name, container_size, free_days, day_from, day_to, daily_rate, currency)
SELECT t.name, t.sz, t.free_d, t.df, t.dt, t.rate, 'INR'
FROM (VALUES
    ('Standard 20ft Slab 1 (Days 6-10)', '20FT', 5, 6, 10, 100.00),
    ('Standard 20ft Slab 2 (Days 11-20)', '20FT', 5, 11, 20, 150.00),
    ('Standard 20ft Slab 3 (Day 21+)', '20FT', 5, 21, NULL::INTEGER, 200.00),
    ('Standard 40ft Slab 1 (Days 6-10)', '40FT', 5, 6, 10, 200.00),
    ('Standard 40ft Slab 2 (Days 11-20)', '40FT', 5, 11, 20, 300.00),
    ('Standard 40ft Slab 3 (Day 21+)', '40FT', 5, 21, NULL::INTEGER, 400.00),
    ('Standard 45ft Slab 1 (Days 6-10)', '45FT', 5, 6, 10, 225.00),
    ('Standard 45ft Slab 2 (Days 11-20)', '45FT', 5, 11, 20, 340.00),
    ('Standard 45ft Slab 3 (Day 21+)', '45FT', 5, 21, NULL::INTEGER, 450.00)
) AS t(name, sz, free_d, df, dt, rate)
WHERE NOT EXISTS (SELECT 1 FROM storage_tariffs WHERE tariff_name = t.name);

ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS financial_year VARCHAR(20) DEFAULT '2026-27';
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS currency VARCHAR(10) NOT NULL DEFAULT 'INR';
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS exchange_rate NUMERIC(12, 4) NOT NULL DEFAULT 1.0000;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS round_off NUMERIC(10, 2) NOT NULL DEFAULT 0;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS amount_in_words VARCHAR(500);
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS due_date DATE;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS billing_key VARCHAR(120);
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS cancel_reason TEXT;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS cancelled_by VARCHAR(120);
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS finalized_by VARCHAR(120);
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS finalized_at TIMESTAMP;
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS eir_number VARCHAR(50);
ALTER TABLE depot_invoices ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX IF NOT EXISTS uq_invoice_billing_key
    ON depot_invoices(billing_key)
    WHERE billing_key IS NOT NULL AND status <> 'CANCELLED';

ALTER TABLE payment_receipts ADD COLUMN IF NOT EXISTS currency VARCHAR(10) NOT NULL DEFAULT 'INR';
ALTER TABLE payment_receipts ADD COLUMN IF NOT EXISTS unallocated_amount NUMERIC(12, 2) NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS payment_allocations (
    allocation_id    BIGSERIAL PRIMARY KEY,
    receipt_id       BIGINT NOT NULL REFERENCES payment_receipts(receipt_id) ON DELETE CASCADE,
    invoice_id       BIGINT NOT NULL REFERENCES depot_invoices(invoice_id),
    allocated_amount NUMERIC(12, 2) NOT NULL,
    is_advance       BOOLEAN NOT NULL DEFAULT FALSE,
    allocated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS debit_notes (
    debit_note_id  BIGSERIAL PRIMARY KEY,
    debit_note_no  VARCHAR(50) NOT NULL UNIQUE,
    invoice_id     BIGINT,
    invoice_no     VARCHAR(50),
    customer_name  VARCHAR(150) NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    currency       VARCHAR(10) NOT NULL DEFAULT 'INR',
    reason         TEXT NOT NULL,
    status         VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    issued_by      VARCHAR(120),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 10. Granular RBAC, Depot Access & Security Hardening (Sections 10, 14, 15, 19)
CREATE TABLE IF NOT EXISTS action_permissions (
    action_perm_id     BIGSERIAL PRIMARY KEY,
    role_id            BIGINT NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    module_key         VARCHAR(50) NOT NULL,
    can_view           BOOLEAN NOT NULL DEFAULT FALSE,
    can_create         BOOLEAN NOT NULL DEFAULT FALSE,
    can_edit           BOOLEAN NOT NULL DEFAULT FALSE,
    can_delete_draft   BOOLEAN NOT NULL DEFAULT FALSE,
    can_approve        BOOLEAN NOT NULL DEFAULT FALSE,
    can_reject         BOOLEAN NOT NULL DEFAULT FALSE,
    can_cancel         BOOLEAN NOT NULL DEFAULT FALSE,
    can_export         BOOLEAN NOT NULL DEFAULT FALSE,
    can_print          BOOLEAN NOT NULL DEFAULT FALSE,
    can_import         BOOLEAN NOT NULL DEFAULT FALSE,
    can_release_hold   BOOLEAN NOT NULL DEFAULT FALSE,
    can_override       BOOLEAN NOT NULL DEFAULT FALSE,
    can_view_financial BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE(role_id, module_key)
);

-- Add missing module keys into role_permissions for all 4 roles cleanly
INSERT INTO role_permissions (role_id, module_key, access_level)
SELECT r.role_id, m.mod_key,
    CASE
        WHEN r.role_code = 'ADMIN' THEN 'FULL'
        WHEN r.role_code = 'SUPERVISOR' AND m.mod_key IN ('booking','workOrder','qualityCheck') THEN 'FULL'
        WHEN r.role_code = 'SUPERVISOR' THEN 'NONE'
        WHEN r.role_code = 'SURVEYOR' AND m.mod_key IN ('booking','workOrder') THEN 'VIEW'
        WHEN r.role_code = 'SURVEYOR' AND m.mod_key = 'qualityCheck' THEN 'FULL'
        WHEN r.role_code = 'SURVEYOR' THEN 'NONE'
        WHEN r.role_code = 'ACCOUNTS' AND m.mod_key IN ('booking','workOrder') THEN 'VIEW'
        WHEN r.role_code = 'ACCOUNTS' AND m.mod_key = 'payment' THEN 'FULL'
        ELSE 'NONE'
    END
FROM roles r
CROSS JOIN (VALUES ('booking'),('workOrder'),('qualityCheck'),('payment'),('auditLogs')) AS m(mod_key)
WHERE NOT EXISTS (
    SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.role_id AND rp.module_key = m.mod_key
);

-- Seed granular action permissions aligned with Section 10 Permission Matrix
INSERT INTO action_permissions (
    role_id, module_key, can_view, can_create, can_edit, can_delete_draft, can_approve,
    can_reject, can_cancel, can_export, can_print, can_import, can_release_hold, can_override, can_view_financial
)
SELECT
    rp.role_id,
    rp.module_key,
    (rp.access_level <> 'NONE'),
    (rp.access_level IN ('FULL', 'CREATE', 'LIMITED') AND rp.module_key NOT IN ('approval', 'auditLogs')),
    (rp.access_level IN ('FULL', 'CREATE', 'LIMITED')),
    (rp.access_level = 'FULL'),
    (r.role_code = 'ADMIN' OR (rp.access_level = 'FULL' AND rp.module_key IN ('qualityCheck'))),
    (r.role_code = 'ADMIN'),
    (r.role_code = 'ADMIN' OR (r.role_code = 'ACCOUNTS' AND rp.module_key IN ('invoice', 'payment'))),
    (rp.access_level <> 'NONE'),
    (rp.access_level <> 'NONE'),
    (r.role_code = 'ADMIN' OR (rp.access_level = 'FULL' AND rp.module_key IN ('gateIn', 'masters'))),
    (r.role_code = 'ADMIN'),
    (r.role_code = 'ADMIN'),
    (r.role_code IN ('ADMIN', 'ACCOUNTS'))
FROM role_permissions rp
JOIN roles r ON r.role_id = rp.role_id
ON CONFLICT (role_id, module_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS user_depots (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES app_users(user_id) ON DELETE CASCADE,
    depot_id    BIGINT NOT NULL REFERENCES depot_masters(depot_id) ON DELETE CASCADE,
    is_default  BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE(user_id, depot_id)
);

ALTER TABLE app_users ADD COLUMN IF NOT EXISTS all_depots_access BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS failed_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS last_login_at TIMESTAMP;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS password_updated_at TIMESTAMP;

UPDATE app_users SET all_depots_access = TRUE WHERE role = 'System Admin';

INSERT INTO user_depots (user_id, depot_id, is_default)
SELECT u.user_id, d.depot_id, (d.depot_id = COALESCE(u.depot_id, 1))
FROM app_users u
CROSS JOIN depot_masters d
WHERE u.role = 'System Admin' OR d.depot_id = COALESCE(u.depot_id, 1)
ON CONFLICT (user_id, depot_id) DO NOTHING;

ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS actor_user_id BIGINT;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS depot_name VARCHAR(150);
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS previous_values TEXT;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS updated_values TEXT;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS reason TEXT;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS approval_ref VARCHAR(80);
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS result VARCHAR(30) NOT NULL DEFAULT 'SUCCESS';

ALTER TABLE depot_notifications ADD COLUMN IF NOT EXISTS target_role VARCHAR(50);
ALTER TABLE depot_notifications ADD COLUMN IF NOT EXISTS reference_key VARCHAR(120);
ALTER TABLE depot_notifications ADD COLUMN IF NOT EXISTS route_path VARCHAR(150);
ALTER TABLE depot_notifications ADD COLUMN IF NOT EXISTS email_sent BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_notification_ref_key
    ON depot_notifications(reference_key)
    WHERE reference_key IS NOT NULL;

-- 11. Complete Dynamic Masters (Section 13)
CREATE TABLE IF NOT EXISTS company_masters (
    company_id    BIGSERIAL PRIMARY KEY,
    company_code  VARCHAR(30) NOT NULL UNIQUE,
    company_name  VARCHAR(150) NOT NULL,
    gstin         VARCHAR(30),
    pan           VARCHAR(20),
    email         VARCHAR(150),
    phone         VARCHAR(40),
    address       TEXT,
    base_currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    timezone      VARCHAR(50) NOT NULL DEFAULT 'Asia/Kolkata',
    is_active     BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO company_masters (company_code, company_name, gstin, pan, email, phone, address, base_currency, timezone)
VALUES ('TSN', 'TSN Enterprises Pvt Ltd', '33AAACT1234M1Z5', 'AAACT1234M', 'ops@tsnenterprises.com', '+91-44-2524-8890', 'Plot 14, Harbor Express Way, Ennore, Chennai - 600057', 'INR', 'Asia/Kolkata')
ON CONFLICT (company_code) DO NOTHING;

CREATE TABLE IF NOT EXISTS driver_masters (
    driver_id        BIGSERIAL PRIMARY KEY,
    driver_code      VARCHAR(30) NOT NULL UNIQUE,
    driver_name      VARCHAR(120) NOT NULL,
    license_no       VARCHAR(60) NOT NULL,
    phone            VARCHAR(30) NOT NULL,
    transporter_name VARCHAR(120),
    is_active        BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO driver_masters (driver_code, driver_name, license_no, phone, transporter_name)
VALUES
    ('DRV-001', 'Karthik M', 'TN04-2021-889012', '+91-98401-22310', 'SVT Transport'),
    ('DRV-002', 'Murugan S', 'TN18-2020-441290', '+91-98402-55411', 'Sri Lakshmi Freight'),
    ('DRV-003', 'Ramesh K', 'TN09-2019-330912', '+91-98403-77822', 'SVT Transport')
ON CONFLICT (driver_code) DO NOTHING;

CREATE TABLE IF NOT EXISTS vehicle_masters (
    vehicle_id       BIGSERIAL PRIMARY KEY,
    vehicle_no       VARCHAR(40) NOT NULL UNIQUE,
    trailer_no       VARCHAR(40),
    vehicle_type     VARCHAR(40) NOT NULL DEFAULT '40FT_TRAILER',
    transporter_name VARCHAR(120),
    is_active        BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO vehicle_masters (vehicle_no, trailer_no, vehicle_type, transporter_name)
VALUES
    ('TN04AS5762', 'TRL-01-40', '40FT_TRAILER', 'SVT Transport'),
    ('TN88Z2239', 'TRL-02-20', '20FT_TRAILER', 'Sri Lakshmi Freight'),
    ('TN18AB4491', 'TRL-03-40', '40FT_TRAILER', 'SVT Transport')
ON CONFLICT (vehicle_no) DO NOTHING;

CREATE TABLE IF NOT EXISTS port_masters (
    port_id    BIGSERIAL PRIMARY KEY,
    port_code  VARCHAR(20) NOT NULL UNIQUE,
    port_name  VARCHAR(120) NOT NULL,
    country    VARCHAR(80) NOT NULL,
    is_active  BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO port_masters (port_code, port_name, country)
VALUES
    ('INMAA', 'Chennai Port', 'India'),
    ('INENR', 'Kamarajar Port Ennore', 'India'),
    ('SGSIN', 'Singapore Port', 'Singapore'),
    ('LKCMB', 'Colombo Port', 'Sri Lanka'),
    ('AEJEA', 'Jebel Ali Port', 'UAE')
ON CONFLICT (port_code) DO NOTHING;

CREATE TABLE IF NOT EXISTS tax_masters (
    tax_id     BIGSERIAL PRIMARY KEY,
    tax_code   VARCHAR(20) NOT NULL UNIQUE,
    tax_name   VARCHAR(100) NOT NULL,
    tax_rate   NUMERIC(6, 2) NOT NULL,
    tax_type   VARCHAR(30) NOT NULL DEFAULT 'GST',
    is_active  BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO tax_masters (tax_code, tax_name, tax_rate, tax_type)
VALUES
    ('GST18', 'GST 18%', 18.00, 'GST'),
    ('GST12', 'GST 12%', 12.00, 'GST'),
    ('GST5', 'GST 5%', 5.00, 'GST'),
    ('ZERO', 'Zero Rated / Export', 0.00, 'EXEMPT')
ON CONFLICT (tax_code) DO NOTHING;

CREATE TABLE IF NOT EXISTS currency_masters (
    currency_id          BIGSERIAL PRIMARY KEY,
    currency_code        VARCHAR(10) NOT NULL UNIQUE,
    currency_name        VARCHAR(60) NOT NULL,
    symbol               VARCHAR(10) NOT NULL,
    exchange_rate_to_inr NUMERIC(12, 4) NOT NULL DEFAULT 1.0000,
    is_base              BOOLEAN NOT NULL DEFAULT FALSE,
    is_active            BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO currency_masters (currency_code, currency_name, symbol, exchange_rate_to_inr, is_base)
VALUES
    ('INR', 'Indian Rupee', '₹', 1.0000, TRUE),
    ('USD', 'US Dollar', '$', 86.5000, FALSE),
    ('EUR', 'Euro', '€', 93.2000, FALSE),
    ('SGD', 'Singapore Dollar', 'S$', 64.1000, FALSE)
ON CONFLICT (currency_code) DO NOTHING;

CREATE TABLE IF NOT EXISTS payment_terms_masters (
    term_id         BIGSERIAL PRIMARY KEY,
    term_code       VARCHAR(30) NOT NULL UNIQUE,
    term_name       VARCHAR(100) NOT NULL,
    credit_days     INTEGER NOT NULL DEFAULT 0,
    require_advance BOOLEAN NOT NULL DEFAULT FALSE,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO payment_terms_masters (term_code, term_name, credit_days, require_advance)
VALUES
    ('CASH', 'Cash / Immediate Clearance', 0, TRUE),
    ('ADVANCE', '100% Advance Before Release', 0, TRUE),
    ('NET15', 'Net 15 Days Credit', 15, FALSE),
    ('NET30', 'Net 30 Days Credit', 30, FALSE),
    ('NET45', 'Net 45 Days Credit', 45, FALSE)
ON CONFLICT (term_code) DO NOTHING;

CREATE TABLE IF NOT EXISTS hold_reason_masters (
    hold_reason_id    BIGSERIAL PRIMARY KEY,
    hold_type         VARCHAR(50) NOT NULL,
    reason_code       VARCHAR(30) NOT NULL UNIQUE,
    description       VARCHAR(255) NOT NULL,
    default_authority VARCHAR(60) NOT NULL DEFAULT 'System Admin',
    is_active         BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO hold_reason_masters (hold_type, reason_code, description, default_authority)
VALUES
    ('DO_NOT_LIFT', 'DNL-STR', 'Critical Structural Damage Hold', 'System Admin'),
    ('SHIPPING_LINE_HOLD', 'SL-OFFHIRE', 'Shipping Line Off-Hire / Embargo Hold', 'System Admin'),
    ('CUSTOMER_HOLD', 'CUST-REQ', 'Customer Requested Hold Pending Instructions', 'Yard Supervisor'),
    ('DAMAGE_HOLD', 'DMG-CRIT', 'Major Damage Requiring Line Approval', 'System Admin'),
    ('FINANCIAL_HOLD', 'FIN-DUES', 'Pending Freight / Depot Outstanding Dues', 'Accounts'),
    ('DOCUMENTATION_HOLD', 'DOC-BL', 'Missing / Discrepant BL or DO Verification', 'Yard Supervisor'),
    ('CUSTOMS_HOLD', 'CUS-INSP', 'Customs Examination / Seal Verification Hold', 'System Admin'),
    ('ADMINISTRATIVE_HOLD', 'ADM-LOCK', 'Administrative Investigation / Audit Hold', 'System Admin')
ON CONFLICT (reason_code) DO NOTHING;

-- 12. EDI Partner Config & Transactions (Section 16)
CREATE TABLE IF NOT EXISTS edi_partner_configs (
    config_id            BIGSERIAL PRIMARY KEY,
    shipping_line        VARCHAR(120) NOT NULL,
    message_type         VARCHAR(20) NOT NULL,
    sender_id            VARCHAR(60) NOT NULL,
    receiver_id          VARCHAR(60) NOT NULL,
    endpoint_url         VARCHAR(255),
    test_mode            BOOLEAN NOT NULL DEFAULT TRUE,
    transmission_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    is_active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(shipping_line, message_type)
);

INSERT INTO edi_partner_configs (shipping_line, message_type, sender_id, receiver_id, test_mode, transmission_enabled)
VALUES
    ('HUB&LINKS', 'CODECO', 'TSNDEPOT', 'HUBLINKS', TRUE, FALSE),
    ('HUB&LINKS', 'COEDOR', 'TSNDEPOT', 'HUBLINKS', TRUE, FALSE),
    ('HUB&LINKS', 'DESTIM', 'TSNDEPOT', 'HUBLINKS', TRUE, FALSE),
    ('MAERSK', 'CODECO', 'TSNDEPOT', 'MAEU', TRUE, FALSE),
    ('MAERSK', 'COEDOR', 'TSNDEPOT', 'MAEU', TRUE, FALSE),
    ('MAERSK', 'DESTIM', 'TSNDEPOT', 'MAEU', TRUE, FALSE)
ON CONFLICT (shipping_line, message_type) DO NOTHING;

CREATE TABLE IF NOT EXISTS edi_transactions (
    edi_id           BIGSERIAL PRIMARY KEY,
    message_ref_no   VARCHAR(60) NOT NULL UNIQUE,
    message_type     VARCHAR(20) NOT NULL,
    shipping_line    VARCHAR(120) NOT NULL,
    sender_id        VARCHAR(60) NOT NULL,
    receiver_id      VARCHAR(60) NOT NULL,
    container_number VARCHAR(20),
    gate_in_id       BIGINT,
    payload_text     TEXT NOT NULL,
    status           VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
    ack_ref          VARCHAR(80),
    error_message    TEXT,
    retry_count      INTEGER NOT NULL DEFAULT 0,
    test_mode        BOOLEAN NOT NULL DEFAULT TRUE,
    created_by       VARCHAR(120),
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at          TIMESTAMP
);

-- Seed sample Shipping Lines & Container Grades & Charge Codes into general_masters if missing
INSERT INTO general_masters (gm_reference_code, gm_code, gm_name, gm_description, sort_order, is_active)
SELECT v.ref, v.code, v.name, v.descr, v.srt, TRUE
FROM (VALUES
    ('CONTAINER_GRADE', 'A', 'Grade A (Food / Export Prime)', 'Premium cargo-worthy', 1),
    ('CONTAINER_GRADE', 'B', 'Grade B (General Cargo)', 'Standard clean', 2),
    ('CONTAINER_GRADE', 'C/W', 'Cargo Worthy', 'Standard seaworthy', 3),
    ('CONTAINER_GRADE', 'IICL', 'IICL-6 Certified', 'IICL inspected', 4),
    ('SHIPPING_LINE', 'HUB&LINKS', 'HUB&LINKS Shipping Line', 'Partner line', 1),
    ('SHIPPING_LINE', 'MAERSK', 'Maersk Line (MAEU)', 'Partner line', 2),
    ('SHIPPING_LINE', 'MSC', 'Mediterranean Shipping Company', 'Partner line', 3),
    ('SHIPPING_LINE', 'CMA', 'CMA CGM Group', 'Partner line', 4)
) AS v(ref, code, name, descr, srt)
WHERE NOT EXISTS (
    SELECT 1 FROM general_masters g WHERE g.gm_reference_code = v.ref AND g.gm_code = v.code
);

-- Link existing in-yard containers to hierarchical yard slots (tier 01 where matching)
UPDATE yard_slots s
SET occupied_gate_in_id = g.dgi_id,
    occupied_container_no = g.dgi_con_number
FROM depot_gate_in g
WHERE g.dgi_status <> 'GATE_OUT'
  AND g.dgi_dp_id = s.depot_id
  AND g.dgi_yard_slot = s.short_code
  AND s.tier_no = '01'
  AND s.occupied_gate_in_id IS NULL;

-- System Settings V1.0.3 + TEU Conversion Rules
INSERT INTO system_settings (setting_key, setting_value, description)
VALUES
    ('app.version', 'V1.0.3', 'Current production ERP version'),
    ('app.timezone', 'Asia/Kolkata', 'Configured enterprise display timezone'),
    ('app.date_format', 'DD-MM-YYYY', 'Configured display date format'),
    ('teu.factor.20', '1.0', 'TEU conversion factor for 20ft containers'),
    ('teu.factor.40', '2.0', 'TEU conversion factor for 40ft containers'),
    ('teu.factor.45', '2.25', 'TEU conversion factor for 45ft containers'),
    ('auth.max_failed_attempts', '5', 'Maximum failed login attempts before temporary lockout'),
    ('auth.lockout_minutes', '15', 'Lockout window in minutes after exceeded failed attempts'),
    ('edi.external_transmission_enabled', 'false', 'Global safety switch for external EDI dispatch')
ON CONFLICT (setting_key) DO UPDATE SET setting_value = CASE
    WHEN system_settings.setting_key = 'app.version' THEN 'V1.0.3'
    ELSE system_settings.setting_value
END;
