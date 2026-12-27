USE supermarket;

-- එක වරක් පමණක් run කරන්න
ALTER TABLE items ADD COLUMN reorder_level DECIMAL(10,2) NOT NULL DEFAULT 20;
UPDATE items SET reorder_level = 5000 WHERE unit_type IN ('G','ML') AND item_id > 0;

CREATE TABLE restock_log (
    log_id       INT AUTO_INCREMENT PRIMARY KEY,
    item_id      INT NOT NULL,
    qty_added    DECIMAL(10,2) NOT NULL,
    old_stock    DECIMAL(10,2) NOT NULL,
    new_stock    DECIMAL(10,2) NOT NULL,
    restocked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (item_id) REFERENCES items(item_id)
);
