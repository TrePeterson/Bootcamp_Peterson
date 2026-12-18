-- Choose the workshop database before running this script.

-- TABLE 1: Dealerships

CREATE TABLE IF NOT EXISTS dealerships (
    dealership_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    address VARCHAR(50) NOT NULL,
    phone VARCHAR(12) NOT NULL
);


-- TABLE 2: Vehicles

CREATE TABLE IF NOT EXISTS vehicles (
    VIN VARCHAR(17) PRIMARY KEY,
    year INT NOT NULL,
    make VARCHAR(30) NOT NULL,
    model VARCHAR(30) NOT NULL,
    vehicle_type VARCHAR(30),
    color VARCHAR(20),
    mileage INT,
    price DECIMAL(10, 2),
    SOLD BOOLEAN DEFAULT FALSE
);


-- TABLE 3: Inventory

CREATE TABLE IF NOT EXISTS inventory (
    dealership_id INT NOT NULL,
    VIN VARCHAR(17) NOT NULL UNIQUE,

    PRIMARY KEY (dealership_id, VIN),

    FOREIGN KEY (dealership_id)
        REFERENCES dealerships(dealership_id),

    FOREIGN KEY (VIN)
        REFERENCES vehicles(VIN)
);


-- TABLE 4: Sales Contracts

CREATE TABLE IF NOT EXISTS sales_contracts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    VIN VARCHAR(17) NOT NULL,
    dealership_id INT NOT NULL,
    customer_name VARCHAR(100),
    sale_date DATE NOT NULL,
    sale_price DECIMAL(10, 2),

    FOREIGN KEY (VIN)
        REFERENCES vehicles(VIN),

    FOREIGN KEY (dealership_id)
        REFERENCES dealerships(dealership_id)
);


-- TABLE 5: Lease Contracts

CREATE TABLE IF NOT EXISTS lease_contracts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    VIN VARCHAR(17) NOT NULL,
    dealership_id INT NOT NULL,
    customer_name VARCHAR(100),
    lease_date DATE NOT NULL,
    monthly_payment DECIMAL(10, 2),
    lease_months INT,

    FOREIGN KEY (VIN)
        REFERENCES vehicles(VIN),

    FOREIGN KEY (dealership_id)
        REFERENCES dealerships(dealership_id)
);
