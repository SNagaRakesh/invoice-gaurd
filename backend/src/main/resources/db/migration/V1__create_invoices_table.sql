
CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    vendor_name VARCHAR(255),
    invoice_number VARCHAR(100),

    invoice_date TIMESTAMP,
    due_date TIMESTAMP,

    subtotal DECIMAL(15, 2),
    tax_amount DECIMAL(15, 2),
    total_amount DECIMAL(15, 2),

    currency VARCHAR(10),

    extraction_source VARCHAR(50),
    verification_status VARCHAR(50),

    original_file_name VARCHAR(255),

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ON UPDATE CURRENT_TIMESTAMP);
