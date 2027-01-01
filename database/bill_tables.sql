-- ============================================================================
-- Bill Search & Reprint Module - New Tables Only
-- Database: superMarket (existing database — DO NOT create a new DB)
-- Safety: Does NOT alter, drop, or modify existing tables (`items`, `user`).
-- ============================================================================

USE pos_db;

-- ----------------------------------------------------------------------------
-- Table: bills
-- Stores bill header, optional customer details, and payment summary.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bills` (
  `bill_id` INT NOT NULL AUTO_INCREMENT,
  `bill_no` VARCHAR(30) NOT NULL,
  `bill_date` DATE NOT NULL,
  `bill_time` TIME NOT NULL,
  `customer_phone` VARCHAR(20) DEFAULT NULL,
  `customer_address` VARCHAR(255) DEFAULT NULL,
  `total_discount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `total_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `amount_paid` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `balance_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  PRIMARY KEY (`bill_id`),
  UNIQUE KEY `uk_bills_bill_no` (`bill_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ----------------------------------------------------------------------------
-- Table: bill_items
-- Stores individual purchased line items linked to `bills.bill_id`.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bill_items` (
  `bill_item_id` INT NOT NULL AUTO_INCREMENT,
  `bill_id` INT NOT NULL,
  `item_name` VARCHAR(150) NOT NULL,
  `item_qty` DECIMAL(10,2) NOT NULL,
  `unit_price` DECIMAL(10,2) NOT NULL,
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `line_total` DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (`bill_item_id`),
  KEY `idx_bill_items_bill_id` (`bill_id`),
  CONSTRAINT `fk_bill_items_bill_id`
    FOREIGN KEY (`bill_id`) REFERENCES `bills` (`bill_id`)
    ON DELETE CASCADE
    ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ============================================================================
-- SAMPLE / TEST DATA (REMOVE OR SKIP IN PRODUCTION)
-- Allows testing Bill Search & Reprint immediately before bill saving is done.
-- ============================================================================

INSERT IGNORE INTO `bills`
  (`bill_no`, `bill_date`, `bill_time`, `customer_phone`, `customer_address`,
   `total_discount`, `total_price`, `amount_paid`, `balance_amount`)
VALUES
  ('BILL-0001', '2026-12-28', '14:35:20', '0771234567', 'No. 45, Galle Road, Colombo 03',
   8.50, 2601.50, 3000.00, 398.50),
  ('BILL-0002', '2026-12-30', '09:15:45', '0719876543', '12/B Temple Lane, Kandy',
   82.50, 2437.50, 2500.00, 62.50),
  ('BILL-0003', '2027-01-01', '11:05:10', NULL, NULL,
   0.00, 1710.00, 2000.00, 290.00);

-- Insert sample items only if each bill currently has no items (safe to re-run)
INSERT INTO `bill_items`
  (`bill_id`, `item_name`, `item_qty`, `unit_price`, `discount_amount`, `line_total`)
SELECT b.`bill_id`, v.`item_name`, v.`item_qty`, v.`unit_price`, v.`discount_amount`, v.`line_total`
FROM `bills` b
JOIN (
  SELECT 'BILL-0001' AS `bill_no`, 'Full Cream Milk Powder 400g' AS `item_name`, 2.00 AS `item_qty`, 1080.00 AS `unit_price`, 0.00 AS `discount_amount`, 2160.00 AS `line_total`
  UNION ALL SELECT 'BILL-0001', 'Red Lentils Mysore Dhal (Loose)', 5.00, 34.00, 8.50, 161.50
  UNION ALL SELECT 'BILL-0001', 'White Sandwich Bread Loaf', 1.00, 280.00, 0.00, 280.00
) v ON b.`bill_no` = v.`bill_no`
WHERE NOT EXISTS (SELECT 1 FROM `bill_items` bi WHERE bi.`bill_id` = b.`bill_id`);

INSERT INTO `bill_items`
  (`bill_id`, `item_name`, `item_qty`, `unit_price`, `discount_amount`, `line_total`)
SELECT b.`bill_id`, v.`item_name`, v.`item_qty`, v.`unit_price`, v.`discount_amount`, v.`line_total`
FROM `bills` b
JOIN (
  SELECT 'BILL-0002' AS `bill_no`, 'Ceylon Black Tea 200g' AS `item_name`, 2.00 AS `item_qty`, 680.00 AS `unit_price`, 0.00 AS `discount_amount`, 1360.00 AS `line_total`
  UNION ALL SELECT 'BILL-0002', 'Tomatoes', 10.00, 30.00, 30.00, 270.00
  UNION ALL SELECT 'BILL-0002', 'Mineral Water Bottle 1.5L', 3.00, 170.00, 0.00, 510.00
  UNION ALL SELECT 'BILL-0002', 'Hand Sanitizer Gel 100ml', 1.00, 350.00, 52.50, 297.50
) v ON b.`bill_no` = v.`bill_no`
WHERE NOT EXISTS (SELECT 1 FROM `bill_items` bi WHERE bi.`bill_id` = b.`bill_id`);

INSERT INTO `bill_items`
  (`bill_id`, `item_name`, `item_qty`, `unit_price`, `discount_amount`, `line_total`)
SELECT b.`bill_id`, v.`item_name`, v.`item_qty`, v.`unit_price`, v.`discount_amount`, v.`line_total`
FROM `bills` b
JOIN (
  SELECT 'BILL-0003' AS `bill_no`, 'Cream Cracker Biscuits 190g' AS `item_name`, 3.00 AS `item_qty`, 290.00 AS `unit_price`, 0.00 AS `discount_amount`, 870.00 AS `line_total`
  UNION ALL SELECT 'BILL-0003', 'Ginger Beer 1.5L', 2.00, 420.00, 0.00, 840.00
) v ON b.`bill_no` = v.`bill_no`
WHERE NOT EXISTS (SELECT 1 FROM `bill_items` bi WHERE bi.`bill_id` = b.`bill_id`);
