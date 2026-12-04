CREATE TABLE IF NOT EXISTS `pos_sales` (
  `sale_id` INT NOT NULL AUTO_INCREMENT,
  `receipt_no` VARCHAR(40) NOT NULL,
  `cashier_id` INT NOT NULL,
  `sale_date` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `sale_status` ENUM('HELD','COMPLETED','CANCELLED') NOT NULL DEFAULT 'HELD',
  `subtotal` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `item_discount_total` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `bill_discount_type` ENUM('NONE','PERCENT','FIXED') NOT NULL DEFAULT 'NONE',
  `bill_discount_value` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `bill_discount_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `grand_total` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `stock_deducted` TINYINT(1) NOT NULL DEFAULT 0,
  `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  `completed_at` DATETIME NULL DEFAULT NULL,
  PRIMARY KEY (`sale_id`),
  UNIQUE KEY `uq_pos_sales_receipt_no` (`receipt_no`),
  KEY `idx_pos_sales_cashier` (`cashier_id`),
  CONSTRAINT `fk_pos_sales_cashier` FOREIGN KEY (`cashier_id`) REFERENCES `user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `pos_sale_items` (
  `sale_item_id` INT NOT NULL AUTO_INCREMENT,
  `sale_id` INT NOT NULL,
  `item_id` INT NULL DEFAULT NULL,
  `source_type` ENUM('PRODUCT','CUSTOM') NOT NULL DEFAULT 'PRODUCT',
  `item_name_snapshot` VARCHAR(150) NOT NULL,
  `quantity` DECIMAL(12,2) NOT NULL,
  `unit_type` ENUM('UNIT','G','ML') NOT NULL DEFAULT 'UNIT',
  `base_qty_snapshot` INT NOT NULL DEFAULT 1,
  `unit_price_snapshot` DECIMAL(10,2) NOT NULL,
  `discount_type` ENUM('NONE','PERCENT','FIXED') NOT NULL DEFAULT 'NONE',
  `discount_value` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `line_total` DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (`sale_item_id`),
  KEY `idx_pos_sale_items_sale` (`sale_id`),
  KEY `idx_pos_sale_items_item` (`item_id`),
  CONSTRAINT `fk_pos_sale_items_sale` FOREIGN KEY (`sale_id`) REFERENCES `pos_sales` (`sale_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_pos_sale_items_item` FOREIGN KEY (`item_id`) REFERENCES `items` (`item_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `pos_payments` (
  `payment_id` INT NOT NULL AUTO_INCREMENT,
  `sale_id` INT NOT NULL,
  `payment_method` ENUM('CASH','CARD','OTHER') NOT NULL,
  `amount` DECIMAL(12,2) NOT NULL,
  `reference_no` VARCHAR(80) NULL DEFAULT NULL,
  `payment_date` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`payment_id`),
  KEY `idx_pos_payments_sale` (`sale_id`),
  CONSTRAINT `fk_pos_payments_sale` FOREIGN KEY (`sale_id`) REFERENCES `pos_sales` (`sale_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `pos_draft_templates` (
  `template_id` INT NOT NULL AUTO_INCREMENT,
  `created_by` INT NOT NULL,
  `template_name` VARCHAR(120) NOT NULL,
  `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`template_id`),
  KEY `idx_pos_draft_templates_user` (`created_by`),
  CONSTRAINT `fk_pos_draft_templates_user` FOREIGN KEY (`created_by`) REFERENCES `user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `pos_draft_items` (
  `draft_item_id` INT NOT NULL AUTO_INCREMENT,
  `template_id` INT NOT NULL,
  `item_id` INT NULL DEFAULT NULL,
  `source_type` ENUM('PRODUCT','CUSTOM') NOT NULL DEFAULT 'PRODUCT',
  `item_name_snapshot` VARCHAR(150) NOT NULL,
  `quantity` DECIMAL(12,2) NOT NULL,
  `unit_type` ENUM('UNIT','G','ML') NOT NULL DEFAULT 'UNIT',
  `base_qty_snapshot` INT NOT NULL DEFAULT 1,
  `unit_price_snapshot` DECIMAL(10,2) NOT NULL,
  `discount_type` ENUM('NONE','PERCENT','FIXED') NOT NULL DEFAULT 'NONE',
  `discount_value` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  PRIMARY KEY (`draft_item_id`),
  KEY `idx_pos_draft_items_template` (`template_id`),
  KEY `idx_pos_draft_items_item` (`item_id`),
  CONSTRAINT `fk_pos_draft_items_template` FOREIGN KEY (`template_id`) REFERENCES `pos_draft_templates` (`template_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_pos_draft_items_item` FOREIGN KEY (`item_id`) REFERENCES `items` (`item_id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

