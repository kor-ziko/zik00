SET @sql = IF(EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'user') AND NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'user' AND column_name = 'country_code'), 'ALTER TABLE `user` ADD COLUMN country_code VARCHAR(2) NULL', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;

SET @sql = IF(EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'homepage_contents') AND NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'homepage_contents' AND column_name = 'target_country'), 'ALTER TABLE homepage_contents ADD COLUMN target_country VARCHAR(2) NULL', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;

CREATE TABLE IF NOT EXISTS japan_customs_snapshots (
  snapshot_id BIGINT NOT NULL AUTO_INCREMENT,
  krw_to_jpy_rate DECIMAL(12,6) NULL,
  rate_from DATE NULL,
  rate_to DATE NULL,
  simplified_tariff_rates LONGTEXT NOT NULL,
  consumption_tax_rate DECIMAL(8,6) NOT NULL,
  exchange_source_url VARCHAR(1000) NOT NULL,
  tariff_source_url VARCHAR(1000) NOT NULL,
  fetched_at DATETIME(6) NOT NULL,
  fallback BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (snapshot_id),
  KEY idx_japan_customs_fetched (fallback, fetched_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payment_transaction (
  payment_transaction_id BIGINT NOT NULL AUTO_INCREMENT,
  order_number VARCHAR(100) NOT NULL,
  user_id BIGINT NOT NULL,
  payment_amount BIGINT NOT NULL,
  currency VARCHAR(10) NOT NULL,
  payment_status VARCHAR(30) NOT NULL,
  paid_at DATETIME(6) NOT NULL,
  PRIMARY KEY (payment_transaction_id),
  UNIQUE KEY uk_payment_transaction_order (order_number),
  KEY idx_payment_transaction_paid (paid_at, payment_transaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS purchase_fulfillment (
  purchase_id BIGINT NOT NULL,
  image_url VARCHAR(1500) NULL,
  source_url VARCHAR(2000) NULL,
  source_unit_price BIGINT NULL,
  source_currency VARCHAR(10) NULL,
  payment_currency VARCHAR(10) NULL,
  tracking_number VARCHAR(100) NULL,
  estimated_packed_weight_grams INT NULL,
  charged_shipping_fee_jpy BIGINT NULL,
  actual_packed_weight_grams INT NULL,
  extra_shipping_fee_jpy BIGINT NOT NULL DEFAULT 0,
  extra_payment_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUIRED',
  PRIMARY KEY (purchase_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS member_message (
  message_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(255) NOT NULL,
  content LONGTEXT NOT NULL,
  read_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (message_id),
  KEY idx_member_message_user_created (user_id, created_at, message_id),
  KEY idx_member_message_user_unread (user_id, read_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'estimated_packed_weight_grams') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN estimated_packed_weight_grams INT NULL', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'source_url') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN source_url VARCHAR(2000) NULL AFTER image_url', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'source_unit_price') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN source_unit_price BIGINT NULL AFTER source_url', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'source_currency') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN source_currency VARCHAR(10) NULL AFTER source_unit_price', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'payment_currency') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN payment_currency VARCHAR(10) NULL AFTER source_currency', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'charged_shipping_fee_jpy') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN charged_shipping_fee_jpy BIGINT NULL', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'actual_packed_weight_grams') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN actual_packed_weight_grams INT NULL', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'extra_shipping_fee_jpy') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN extra_shipping_fee_jpy BIGINT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'extra_payment_status') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN extra_payment_status VARCHAR(20) NOT NULL DEFAULT ''NOT_REQUIRED''', 'SELECT 1');
PREPARE schema_update FROM @sql;
EXECUTE schema_update;
DEALLOCATE PREPARE schema_update;
