USE supermarket;

CREATE TABLE IF NOT EXISTS item_batches (
    batch_id    INT AUTO_INCREMENT PRIMARY KEY,
    item_id     INT NOT NULL,
    supplier_id INT NULL,
    quantity    DECIMAL(10,2) NOT NULL,
    expiry_date DATE NOT NULL,
    FOREIGN KEY (item_id) REFERENCES items(item_id),
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE SET NULL
);
