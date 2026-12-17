-- Seed Master Data and Initial Operational Depot Records

INSERT INTO depot_masters (depot_code, depot_name, address, city, capacity) VALUES
('NPLH', 'North Port Logistics Hub', 'No.66/1B, Vichur 2 Revenue Village, Ennore Port Rd', 'Chennai', 250),
('SCT', 'South Container Terminal', 'Plot 14, Harbor Express Way, Royapuram', 'Chennai', 180),
('WSY', 'Westside Yard', 'Survey 48, Nhava Sheva Logistics Park', 'Navi Mumbai', 220),
('HGW', 'Harbor Gateway', 'Gate 4, Tuticorin Coastal Freight Corridor', 'Tuticorin', 150)
ON CONFLICT (depot_code) DO NOTHING;

-- General Masters
INSERT INTO general_masters (gm_reference_code, gm_code, gm_name, gm_description, sort_order) VALUES
('CONTAINER_SIZE_TYPE', '20GP', '20GP - 20ft General Purpose', 'Standard 20ft dry container', 1),
('CONTAINER_SIZE_TYPE', '20DC', '20DC - 20ft Dry Cargo', '20ft standard dry cargo', 2),
('CONTAINER_SIZE_TYPE', '20OT', '20OT - 20ft Open Top', '20ft open top container', 3),
('CONTAINER_SIZE_TYPE', '20RF', '20RF - 20ft Reefer', '20ft refrigerated container', 4),
('CONTAINER_SIZE_TYPE', '40GP', '40GP - 40ft General Purpose', 'Standard 40ft dry container', 5),
('CONTAINER_SIZE_TYPE', '40DC', '40DC - 40ft Dry Cargo', '40ft standard dry cargo', 6),
('CONTAINER_SIZE_TYPE', '40HC', '40HC - 40ft High Cube', '40ft high cube container', 7),
('CONTAINER_SIZE_TYPE', '40RF', '40RF - 40ft Reefer', '40ft refrigerated container', 8),
('CONTAINER_SIZE_TYPE', '40OT', '40OT - 40ft Open Top', '40ft open top container', 9),
('CONTAINER_SIZE_TYPE', '45HC', '45HC - 45ft High Cube', '45ft high cube container', 10),
('CONTAINER_SIZE_TYPE', '45G1', '45G1 - 45ft ISO High Cube', 'ISO 45G1 container', 11),

('CON_GATEIN_MOVE', 'GATEIN', 'GATEIN - Empty Gate In', 'Standard empty container return', 1),
('CON_GATEIN_MOVE', 'DISC', 'DISC - Vessel Discharge', 'Discharged from vessel into depot', 2),
('CON_GATEIN_MOVE', 'LOAD', 'LOAD - Laden Gate In', 'Loaded container gate in', 3),
('CON_GATEIN_MOVE', 'REP_IN', 'REP_IN - Repair Workshop In', 'Brought in specifically for MNR repair', 4),
('CON_GATEIN_MOVE', 'REPO', 'REPO - Repositioning In', 'Empty repositioning arrival', 5),
('CON_GATEIN_MOVE', 'SOC_IN', 'SOC_IN - Shipper Owned In', 'Shipper owned container return', 6),

('CON_DMG_STATUS', 'NODMG', 'NODMG - Sound / No Damage', 'Container inspected sound', 1),
('CON_DMG_STATUS', 'MINOR', 'MINOR - Minor Damage', 'Minor cosmetic dent or scratch', 2),
('CON_DMG_STATUS', 'REPAIR', 'REPAIR - Repair Required', 'Needs structural or panel repair', 3),
('CON_DMG_STATUS', 'CRIT', 'CRIT - Critical Damage', 'Heavy structural damage - hold', 4),
('CON_DMG_STATUS', 'CLEAN', 'CLEAN - Cleaning Required', 'Requires interior wash/sweeping', 5),

('CON_GRADE', 'A', 'Grade A (Food / Pharma)', 'Top condition food-grade unit', 1),
('CON_GRADE', 'C/W', 'Cargo Worthy (C/W)', 'Seaworthy cargo grade', 2),
('CON_GRADE', 'B', 'Grade B (General)', 'Standard dry cargo grade', 3),
('CON_GRADE', 'DMG', 'Damaged / Workshop', 'Under repair assessment', 4)
ON CONFLICT (gm_reference_code, gm_code) DO NOTHING;

-- Customers / Shipping Lines
INSERT INTO customer_masters (account_id, customer_code, customer_name, customer_type, credit_term, tax_id, email, phone) VALUES
('CUST-8821', 'MAERSK', 'Maersk Logistics Ltd.', 'LINE', '30 Days', 'VAT-9921002', 'ops@maersk-depot.com', '+91-44-25221100'),
('CUST-8822', 'HUBLINKS', 'HUB&LINKS Marine Line', 'LINE', '30 Days', 'GST-33AAACH1234F1Z5', 'dispatch@hublinks.com', '+91-44-25229988'),
('CUST-8823', 'MSC', 'MSC Mediterranean Shipping', 'LINE', '45 Days', 'GST-33AAACM5678G1Z2', 'mnr@msc-india.com', '+91-44-25224433'),
('CUST-8824', 'OFBTECH', 'OFB Tech Pvt Ltd', 'CUSTOMER', '15 Days', 'GST-33AAACO8812K1Z1', 'logistics@ofbtech.com', '+91-9840011223'),
('CUST-8825', 'FRESHARA', 'Freshara Agro Exports', 'CUSTOMER', '30 Days', 'GST-33AAACF4411M1Z8', 'exports@freshara.com', '+91-9840099887'),
('CUST-8826', 'TESTIND', 'TEST INDUSTRIES', 'CUSTOMER', '30 Days', 'GST-33AAACT7711N1Z4', 'supply@testind.com', '+91-9840055443'),
('CUST-8827', 'CMA', 'CMA CGM Agencies India', 'LINE', '30 Days', 'GST-33AAACC1928P1Z9', 'depot@cmacgm-ind.com', '+91-44-25227766')
ON CONFLICT (customer_code) DO NOTHING;

-- Charge Codes
INSERT INTO charge_code_masters (charge_code, description, default_rate, currency, applicable_mode) VALUES
('LOLO', 'Lift On / Lift Off (LOLO)', 120.00, 'USD', 'BOTH'),
('GATE_ADMIN', 'Gate Administrative Fee', 35.00, 'USD', 'BOTH'),
('SURVEY', 'Container Inspection & Survey', 45.00, 'USD', 'Gate-In'),
('STORAGE', 'Yard Storage Charge (Per Day)', 50.00, 'USD', 'Gate-Out'),
('WASHING', 'High-Pressure Interior Washing', 65.00, 'USD', 'Gate-In'),
('REPAIR', 'MNR Approved Repair Charges', 130.00, 'USD', 'Gate-Out'),
('SHIFTING', 'Yard Shifting / Handling Fee', 40.00, 'USD', 'BOTH')
ON CONFLICT (charge_code) DO NOTHING;

-- MNR Masters (IICL Standards)
INSERT INTO mnr_component_masters (component_code, component_name) VALUES
('WWW', 'Bottom Side Rail'),
('RPR', 'Right Side Panel'),
('LPR', 'Left Side Panel'),
('FPR', 'Front End Panel'),
('DRR', 'Door Assembly'),
('ROF', 'Roof Panel'),
('FLR', 'Container Floor'),
('GSK', 'Door Gasket Seal'),
('LKG', 'Locking Rod & Gear'),
('CRP', 'Cross Member'),
('CRN', 'Corner Post')
ON CONFLICT (component_code) DO NOTHING;

INSERT INTO mnr_location_masters (location_code, location_name) VALUES
('DT', 'Door Top'),
('DB', 'Door Bottom'),
('LT', 'Left Top'),
('LB', 'Left Bottom'),
('RT', 'Right Top'),
('RB', 'Right Bottom'),
('FT', 'Front Top'),
('RR', 'Rear End'),
('DR', 'Door Rear'),
('B1', 'Bay 1 Floor'),
('R1', 'Roof Section 1'),
('F1', 'Front Lower Section')
ON CONFLICT (location_code) DO NOTHING;

INSERT INTO mnr_damage_masters (damage_code, damage_name) VALUES
('DT', 'Dented'),
('BT', 'Bent / Bow'),
('BR', 'Broken'),
('CR', 'Cracked'),
('HO', 'Hole / Punctured'),
('CK', 'Corroded / Rusted'),
('MS', 'Missing'),
('CT', 'Cut / Torn'),
('DY', 'Dirty / Oil Stain')
ON CONFLICT (damage_code) DO NOTHING;

INSERT INTO mnr_repair_masters (repair_code, repair_name) VALUES
('PA', 'Patch / Insert'),
('RP', 'Replace'),
('ST', 'Straighten'),
('WD', 'Weld'),
('CL', 'Clean / Wash'),
('RM', 'Remove & Reinstall'),
('SC', 'Scrape & Paint'),
('GW', 'Grind & Weld')
ON CONFLICT (repair_code) DO NOTHING;

INSERT INTO mnr_tariff_masters (component_code, repair_code, size_code, std_mhr, labor_cost, material_cost, default_rp) VALUES
('WWW', 'PA', 'ALL', 1.00, 50.00, 80.00, 'U'),
('RPR', 'PA', 'ALL', 1.50, 75.00, 95.00, 'U'),
('LPR', 'ST', 'ALL', 1.25, 60.00, 35.00, 'U'),
('DRR', 'RP', 'ALL', 2.50, 125.00, 210.00, 'O'),
('FLR', 'CL', 'ALL', 0.75, 35.00, 25.00, 'C'),
('ROF', 'WD', 'ALL', 1.50, 70.00, 45.00, 'U'),
('GSK', 'RP', 'ALL', 0.50, 25.00, 40.00, 'O'),
('CRN', 'ST', 'ALL', 2.00, 100.00, 60.00, 'X')
ON CONFLICT (component_code, repair_code, size_code) DO NOTHING;

-- Seed Gate-In Records (including realistic recent dates relative to CURRENT_DATE so dashboard charts are populated)
INSERT INTO depot_gate_in (
    dgi_serial_no, dgi_eir_number, dgi_dp_id, dgi_depot_name, dgi_date, dgi_time,
    dgi_con_number, dgi_con_size, dgi_con_size_code, dgi_move_id, dgi_move_code,
    dgi_bkg_number, dgi_dmg_status, dgi_dmg_status_code, dgi_do_not_lift,
    dgi_gross_wgt, dgi_tare_wgt, dgi_payload, dgi_grade, dgi_line_name,
    dgi_customer_name, dgi_vehicle_no, dgi_driver_name, dgi_transporter, dgi_seal_no,
    dgi_yard_slot, dgi_status, dgi_remarks, dgi_created_by, dgi_created_by_name
)
SELECT
    v.serial_no, v.eir_no, d.depot_id, d.depot_name, v.in_date, v.in_time,
    v.con_no, sz.gm_id, sz.gm_code, mv.gm_id, mv.gm_code,
    v.bkg_no, dm.gm_id, dm.gm_code, v.do_not_lift,
    v.gross_wgt, v.tare_wgt, (v.gross_wgt - v.tare_wgt), v.grade, v.line_name,
    v.cust_name, v.veh_no, v.drv_name, v.transporter, v.seal_no,
    v.slot, v.status, v.remarks, 1, 'Admin User'
FROM (VALUES
    ('378', 'EIR-2026-001', 'NPLH', CURRENT_DATE - INTERVAL '5 days', '08:30', 'TCLU4567891', '40HC', 'LOAD', 'WGLU1234567', 'NODMG', FALSE, 30480, 3850, 'A', 'HUB&LINKS', 'OFB Tech Pvt Ltd', 'TN04AS5762', 'Rajesh Kumar', 'SVT', 'SL-998877', 'A-01-1', 'IN_YARD', 'Sound condition received'),
    ('379', 'EIR-2026-002', 'NPLH', CURRENT_DATE - INTERVAL '4 days', '10:15', 'MSKU9876543', '20GP', 'DISC', 'WGLU1234568', 'MINOR', FALSE, 24000, 2250, 'C/W', 'MAERSK', 'Maersk Logistics Ltd.', 'KA01AB1234', 'Vikram Singh', 'Speedy Transports', 'SL-112233', 'A-02-2', 'UNDER_ESTIMATION', 'Minor dent on left panel'),
    ('380', 'EIR-2026-003', 'WSY', CURRENT_DATE - INTERVAL '3 days', '11:20', 'WGLU9988776', '40GP', 'GATEIN', 'WGLU1234569', 'REPAIR', FALSE, 30480, 3700, 'B', 'HUB&LINKS', 'TEST INDUSTRIES', 'TN05ZZ5555', 'Anil Gupta', 'SVT', NULL, 'B-01-1', 'UNDER_ESTIMATION', 'Bottom side rail repair needed'),
    ('381', 'EIR-2026-004', 'HGW', CURRENT_DATE - INTERVAL '2 days', '14:00', 'APLU5544332', '45HC', 'REP_IN', 'WGLU1234570', 'CRIT', TRUE, 32500, 4800, 'DMG', 'CMA', 'CMA CGM Agencies India', 'KA53MC4432', 'Suresh R', 'Coastal Haulers', NULL, 'Q-01-1', 'DO_NOT_LIFT', 'Heavy corner post damage - hold'),
    ('382', 'EIR-2026-005', 'SCT', CURRENT_DATE - INTERVAL '1 days', '09:45', 'CMAU7654321', '20GP', 'GATEIN', 'BK-8829103', 'NODMG', FALSE, 24000, 2230, 'A', 'CMA', 'Freshara Agro Exports', 'TN88Z2239', 'Manoj Tiwari', 'SGM', 'SL-556677', 'C-03-1', 'GATE_OUT', 'Released for export stuffing'),
    ('383', 'EIR-2026-006', 'NPLH', CURRENT_DATE, '08:50', 'PONU5678901', '40HC', 'DISC', 'BK-8829201', 'NODMG', FALSE, 30480, 3900, 'C/W', 'MSC', 'MSC Mediterranean Shipping', 'TN01AB4567', 'Karthik M', 'SVT', 'SL-778899', 'A-03-2', 'IN_YARD', 'Empty return clean'),
    ('384', 'EIR-2026-007', 'NPLH', CURRENT_DATE, '10:05', 'LTYU4634500', '20DC', 'REP_IN', 'BK-8829315', 'REPAIR', FALSE, 24000, 2280, 'C/W', 'TEST', 'TEST INDUSTRIES', 'TN09BB8888', 'Tony Stark', 'SVT', NULL, 'B-02-1', 'UNDER_ESTIMATION', 'MNR estimation active')
) AS v(serial_no, eir_no, depot_code, in_date, in_time, con_no, size_code, move_code, bkg_no, dmg_code, do_not_lift, gross_wgt, tare_wgt, grade, line_name, cust_name, veh_no, drv_name, transporter, seal_no, slot, status, remarks)
JOIN depot_masters d ON d.depot_code = v.depot_code
JOIN general_masters sz ON sz.gm_reference_code = 'CONTAINER_SIZE_TYPE' AND sz.gm_code = v.size_code
JOIN general_masters mv ON mv.gm_reference_code = 'CON_GATEIN_MOVE' AND mv.gm_code = v.move_code
JOIN general_masters dm ON dm.gm_reference_code = 'CON_DMG_STATUS' AND dm.gm_code = v.dmg_code
ON CONFLICT (dgi_serial_no) DO NOTHING;

-- Seed MNR Estimations
INSERT INTO depot_estimations (
    estimate_no, gate_in_id, container_number, size_type, line_name, in_date_time,
    in_party, in_grade, in_damage, container_status, workflow_status,
    user_cost, owner_cost, xdmg_cost, cleaning_cost, total_amount, remarks
)
SELECT
    'EST-2026-001', g.dgi_id, g.dgi_con_number, g.dgi_con_size_code, g.dgi_line_name,
    TO_CHAR(g.dgi_date, 'DD-MM-YYYY') || ' ' || g.dgi_time,
    g.dgi_customer_name, g.dgi_grade, 'B', 'AV', 'DRAFT',
    130.00, 0.00, 0.00, 0.00, 130.00, 'Standard patch repair on bottom side rail'
FROM depot_gate_in g WHERE g.dgi_con_number = 'LTYU4634500'
ON CONFLICT (estimate_no) DO NOTHING;

INSERT INTO depot_estimation_items (estimation_id, com, rpr, loc, dmg, lng, wdh, qty, mhr, lct, mct, tot, rp, remarks)
SELECT e.est_id, 'WWW', 'PA', 'DT', 'DT', 4, 2, 1, 1, 50.00, 80.00, 130.00, 'U', 'Bottom rail patch'
FROM depot_estimations e WHERE e.estimate_no = 'EST-2026-001'
AND NOT EXISTS (SELECT 1 FROM depot_estimation_items i WHERE i.estimation_id = e.est_id);

INSERT INTO depot_estimations (
    estimate_no, gate_in_id, container_number, size_type, line_name, in_date_time,
    in_party, in_grade, in_damage, container_status, workflow_status,
    user_cost, owner_cost, xdmg_cost, cleaning_cost, total_amount, remarks
)
SELECT
    'EST-2026-002', g.dgi_id, g.dgi_con_number, g.dgi_con_size_code, g.dgi_line_name,
    TO_CHAR(g.dgi_date, 'DD-MM-YYYY') || ' ' || g.dgi_time,
    g.dgi_customer_name, g.dgi_grade, 'MINOR', 'EST', 'SUBMITTED',
    95.00, 65.00, 0.00, 60.00, 220.00, 'Left panel straightening and floor cleaning'
FROM depot_gate_in g WHERE g.dgi_con_number = 'MSKU9876543'
ON CONFLICT (estimate_no) DO NOTHING;

INSERT INTO depot_estimation_items (estimation_id, com, rpr, loc, dmg, lng, wdh, qty, mhr, lct, mct, tot, rp, remarks)
SELECT e.est_id, v.com, v.rpr, v.loc, v.dmg, v.lng, v.wdh, v.qty, v.mhr, v.lct, v.mct, v.tot, v.rp, v.rem
FROM depot_estimations e
CROSS JOIN (VALUES
    ('LPR', 'ST', 'LT', 'DT', 6, 3, 1, 1.25, 60.00, 35.00, 95.00, 'U', 'Left side panel straighten'),
    ('GSK', 'RP', 'DR', 'BR', 2, 1, 1, 0.50, 25.00, 40.00, 65.00, 'O', 'Door gasket replacement'),
    ('FLR', 'CL', 'B1', 'DY', 12, 8, 1, 0.75, 35.00, 25.00, 60.00, 'C', 'Interior floor pressure wash')
) AS v(com, rpr, loc, dmg, lng, wdh, qty, mhr, lct, mct, tot, rp, rem)
WHERE e.estimate_no = 'EST-2026-002'
AND NOT EXISTS (SELECT 1 FROM depot_estimation_items i WHERE i.estimation_id = e.est_id);

-- Seed Gate-Out Record
INSERT INTO depot_gate_out (
    gate_in_id, dgo_do_number, dgo_eir_number, dgo_booking_number, dgo_container_line,
    dgo_party, dgo_do_valid_till, dgo_stuffing_point, dgo_port_of_discharge, dgo_out_for,
    dgo_size_type_id, dgo_size_type_code, dgo_qty, dgo_container_number, dgo_seal_number,
    dgo_container_type, dgo_truck_number, dgo_driver_name, dgo_transporter, dgo_depot_id,
    dgo_depot_name, dgo_out_date_time, dgo_checked_by, dgo_remarks, dgo_created_by
)
SELECT
    g.dgi_id, 'DO-2026-001', 'EIR-2026-OUT-001', 'RO/MAA/25/12/00031', 'HUB&LINKS',
    'Freshara Agro Exports', CURRENT_DATE + INTERVAL '7 days', 'Chennai CFS', 'Jebel Ali', 'Export',
    g.dgi_con_size, g.dgi_con_size_code, 1, g.dgi_con_number, 'SL-556677',
    '20ft General Purpose', 'TN88Z2239', 'Manoj Tiwari', 'SGM', g.dgi_dp_id,
    g.dgi_depot_name, CURRENT_TIMESTAMP - INTERVAL '4 hours', 'Admin User', 'Released with clean EIR', 1
FROM depot_gate_in g WHERE g.dgi_con_number = 'CMAU7654321'
ON CONFLICT (dgo_do_number) DO NOTHING;

-- Seed Movement Logs for Gate-In and Gate-Out
INSERT INTO depot_movement_logs (
    gate_in_id, depot_name, gate_type, truck_number, container_number, iso_type,
    driver_name, movement_date, movement_time, eir_number, status, seal_number,
    booking_number, line_name, party_name, remarks
)
SELECT
    g.dgi_id, g.dgi_depot_name, 'In', g.dgi_vehicle_no, g.dgi_con_number, g.dgi_con_size_code,
    g.dgi_driver_name, g.dgi_date, g.dgi_time, g.dgi_eir_number,
    CASE WHEN g.dgi_dmg_status_code IN ('REPAIR', 'CRIT') THEN 'Inspection' ELSE 'Completed' END,
    g.dgi_seal_no, g.dgi_bkg_number, g.dgi_line_name, g.dgi_customer_name, g.dgi_remarks
FROM depot_gate_in g
WHERE NOT EXISTS (
    SELECT 1 FROM depot_movement_logs l WHERE l.eir_number = g.dgi_eir_number
);

INSERT INTO depot_movement_logs (
    gate_in_id, gate_out_id, depot_name, gate_type, truck_number, container_number, iso_type,
    driver_name, movement_date, movement_time, eir_number, status, seal_number,
    booking_number, line_name, party_name, remarks
)
SELECT
    o.gate_in_id, o.dgo_id, o.dgo_depot_name, 'Out', o.dgo_truck_number, o.dgo_container_number, o.dgo_size_type_code,
    o.dgo_driver_name, CAST(o.dgo_out_date_time AS DATE), TO_CHAR(o.dgo_out_date_time, 'HH24:MI'), o.dgo_eir_number,
    'Completed', o.dgo_seal_number, o.dgo_booking_number, o.dgo_container_line, o.dgo_party, o.dgo_remarks
FROM depot_gate_out o
WHERE NOT EXISTS (
    SELECT 1 FROM depot_movement_logs l WHERE l.eir_number = o.dgo_eir_number
);

-- Seed Sample Invoice
INSERT INTO depot_invoices (
    invoice_no, mode, depot_id, depot_name, invoice_date, invoice_time, booking_no,
    customer_id, customer_name, account_id, credit_term, tax_id, reference_no,
    container_no, iso_code, container_size, container_status, seal_no, truck_no,
    transporter, container_condition, subtotal, tax_rate, tax_amount, grand_total,
    status, remarks, created_by
)
SELECT
    'INV-2026-001', 'Gate-In', d.depot_id, d.depot_name, CURRENT_DATE, '09:30', 'BK-8829103',
    c.customer_id, c.customer_name, c.account_id, c.credit_term, c.tax_id, 'REF-9921',
    'MSKU9876543', '22G1', '20GP', 'Empty', NULL, 'KA01AB1234',
    'Speedy Transports', 'Minor Damage', 200.00, 10.00, 20.00, 220.00,
    'ISSUED', 'Standard Gate-In handling and inspection survey invoice', 1
FROM depot_masters d, customer_masters c
WHERE d.depot_code = 'NPLH' AND c.customer_code = 'MAERSK'
ON CONFLICT (invoice_no) DO NOTHING;

INSERT INTO depot_invoice_charges (invoice_id, charge_code, description, qty, rate, currency, amount)
SELECT i.invoice_id, v.code, v.descr, v.qty, v.rate, 'USD', v.amt
FROM depot_invoices i
CROSS JOIN (VALUES
    ('LOLO', 'Lift On / Lift Off (LOLO)', 1, 120.00, 120.00),
    ('GATE_ADMIN', 'Gate Administrative Fee', 1, 35.00, 35.00),
    ('SURVEY', 'Container Inspection & Survey', 1, 45.00, 45.00)
) AS v(code, descr, qty, rate, amt)
WHERE i.invoice_no = 'INV-2026-001'
AND NOT EXISTS (SELECT 1 FROM depot_invoice_charges ch WHERE ch.invoice_id = i.invoice_id);
