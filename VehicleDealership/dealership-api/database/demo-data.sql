-- Run once on an empty workshop database. Sample data from Tre Peterson's dealership workshop.
START TRANSACTION;

-- Populate Dealerships

INSERT INTO dealerships (dealership_id, name, address, phone)
VALUES
    (1, 'Neon Drive Motors', '101 Neon Avenue, Night City', '555-0101'),
    (2, 'Chrome Circuit Autos', '202 Cyber Loop, Neo Tokyo', '555-0102'),
    (3, 'SynthWave Exotics', '303 Holo Street, Los Santos', '555-0103');


-- Populate Vehicles

INSERT INTO vehicles
    (VIN, year, make, model, vehicle_type, color, mileage, price, SOLD)
VALUES
    ('CYBERVIN000000001', 2024, 'Tesla', 'Model S Plaid', 'Sedan', 'Midnight Black', 5000, 95000.00, FALSE),
    ('CYBERVIN000000002', 2024, 'Porsche', 'Taycan Turbo S', 'Sedan', 'Neon Blue', 3200, 185000.00, FALSE),
    ('CYBERVIN000000003', 2023, 'Audi', 'RS e-tron GT', 'Sedan', 'Silver', 7400, 132000.00, FALSE),
    ('CYBERVIN000000004', 2024, 'BMW', 'i8 Roadster', 'Coupe', 'Chrome White', 2800, 145000.00, FALSE),
    ('CYBERVIN000000005', 2024, 'Nissan', 'GT-R Nismo', 'Coupe', 'Matte Black', 1900, 220000.00, FALSE),
    ('CYBERVIN000000006', 2023, 'Chevrolet', 'Corvette Z06', 'Coupe', 'Laser Red', 6100, 118000.00, FALSE),
    ('CYBERVIN000000007', 2024, 'Lamborghini', 'Huracan Tecnica', 'Coupe', 'Cyber Green', 1200, 295000.00, FALSE),
    ('CYBERVIN000000008', 2024, 'Mercedes-Benz', 'AMG GT 63', 'Coupe', 'Purple', 3400, 178000.00, FALSE),
    ('CYBERVIN000000009', 2023, 'Lucid', 'Air Sapphire', 'Sedan', 'Electric Blue', 2600, 250000.00, FALSE),
    ('CYBERVIN000000010', 2024, 'Porsche', '911 Turbo S', 'Coupe', 'Hologram Silver', 1500, 245000.00, FALSE),
    ('CYBERVIN000000011', 2023, 'Ford', 'Mustang GT', 'Coupe', 'Red', 8200, 47000.00, FALSE),
    ('CYBERVIN000000012', 2024, 'Toyota', 'GR Supra', 'Coupe', 'White', 3000, 56000.00, FALSE),
    ('CYBERVIN000000013', 2023, 'Dodge', 'Charger Hellcat', 'Sedan', 'Black', 9000, 76000.00, TRUE),
    ('CYBERVIN000000014', 2023, 'BMW', 'M4 Competition', 'Coupe', 'Blue', 6700, 81000.00, TRUE),
    ('CYBERVIN000000015', 2024, 'Lamborghini', 'Urus', 'SUV', 'Yellow', 2100, 270000.00, FALSE);


-- Populate Inventory

INSERT INTO inventory (dealership_id, VIN)
VALUES
    (1, 'CYBERVIN000000001'),
    (1, 'CYBERVIN000000002'),
    (1, 'CYBERVIN000000003'),
    (1, 'CYBERVIN000000011'),
    (2, 'CYBERVIN000000004'),
    (2, 'CYBERVIN000000005'),
    (2, 'CYBERVIN000000006'),
    (2, 'CYBERVIN000000012'),
    (3, 'CYBERVIN000000007'),
    (3, 'CYBERVIN000000008'),
    (3, 'CYBERVIN000000009'),
    (3, 'CYBERVIN000000010');


-- Populate Sales Contracts

INSERT INTO sales_contracts
    (VIN, dealership_id, customer_name, sale_date, sale_price)
VALUES
    ('CYBERVIN000000013', 1, 'Axel Voss', '2026-11-15', 76000.00),
    ('CYBERVIN000000014', 2, 'Nova Quinn', '2026-11-20', 81000.00);


-- Populate Lease Contracts

INSERT INTO lease_contracts
    (VIN, dealership_id, customer_name, lease_date, monthly_payment, lease_months)
VALUES
    ('CYBERVIN000000015', 3, 'Zion Cross', '2026-12-01', 3900.00, 36);

COMMIT;
