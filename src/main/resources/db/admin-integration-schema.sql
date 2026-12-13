-- Keep existing homepage content when enabling country-targeted admin banners.
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'homepage_contents' AND column_name = 'target_country') = 0, 'ALTER TABLE homepage_contents ADD COLUMN target_country VARCHAR(2) NULL', 'SELECT 1');
PREPARE admin_schema_update FROM @sql;
EXECUTE admin_schema_update;
DEALLOCATE PREPARE admin_schema_update;

CREATE TABLE IF NOT EXISTS shipping_invoice (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 warehouse_order_id BIGINT NOT NULL UNIQUE, member_id BIGINT NOT NULL, weight_grams INT NOT NULL,
 length_cm DECIMAL(10,2), width_cm DECIMAL(10,2), height_cm DECIMAL(10,2), carrier VARCHAR(100),
 international_fee_jpy BIGINT NOT NULL, korea_fee_krw BIGINT NOT NULL,
 prepaid_international_jpy BIGINT NOT NULL, prepaid_korea_krw BIGINT NOT NULL,
 refund_credit_jpy BIGINT NOT NULL, refund_credit_krw BIGINT NOT NULL, amount_krw BIGINT NOT NULL,
 state VARCHAR(30), active_payment_id VARCHAR(100) UNIQUE, created_at DATETIME(6) NOT NULL
);

SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'warehouse_order' AND column_name = 'carrier') = 0, 'ALTER TABLE warehouse_order ADD COLUMN carrier VARCHAR(30) NULL', 'SELECT 1');
PREPARE admin_schema_update FROM @sql;
EXECUTE admin_schema_update;
DEALLOCATE PREPARE admin_schema_update;
