DELETE FROM lease_contracts;
DELETE FROM sales_contracts;
DELETE FROM inventory;
DELETE FROM vehicles;
DELETE FROM dealerships;

INSERT INTO dealerships (dealership_id, name, address, phone)
VALUES (1, 'Test Motors', '1 Main St', '555-0100');

INSERT INTO vehicles (vin, year, make, model, vehicle_type, color, mileage, price, sold)
VALUES
    ('4T1BE46K99U000001', 2020, 'Toyota', 'Camry', 'Sedan', 'Red', 20000, 18000.00, false),
    ('2HGFC2F55JH000002', 2022, 'Honda', 'Civic', 'Sedan', 'Blue', 10000, 22000.00, false),
    ('4T3R1RFV7PU000003', 2023, 'Toyota', 'RAV4', 'SUV', 'Blue', 5000, 30000.00, false);
