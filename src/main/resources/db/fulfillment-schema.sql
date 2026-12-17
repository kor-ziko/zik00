CREATE TABLE IF NOT EXISTS fulfillment_inspection (
 receipt_id BIGINT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0, receipt_version BIGINT NOT NULL,
 checked_quantity INT NOT NULL, result VARCHAR(20) NOT NULL, memo VARCHAR(2000), inspector VARCHAR(200), checked_at DATETIME(6)
);
SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_fulfillment' AND column_name = 'selected_options_json') = 0, 'ALTER TABLE purchase_fulfillment ADD COLUMN selected_options_json LONGTEXT NULL', 'SELECT 1');
PREPARE fulfillment_schema_update FROM @sql;
EXECUTE fulfillment_schema_update;
DEALLOCATE PREPARE fulfillment_schema_update;
CREATE TABLE IF NOT EXISTS fulfillment_parcel (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0, member_id BIGINT NOT NULL,
 order_snapshot VARCHAR(2000), destination LONGTEXT NOT NULL, customer_request VARCHAR(500) NOT NULL,
 state VARCHAR(20) NOT NULL, carrier VARCHAR(100), tracking_number VARCHAR(100), created_at DATETIME(6), shipped_at DATETIME(6), delivered_at DATETIME(6)
);
CREATE TABLE IF NOT EXISTS fulfillment_parcel_order (
 parcel_id BIGINT NOT NULL, warehouse_order_id BIGINT NOT NULL UNIQUE,
 FOREIGN KEY (parcel_id) REFERENCES fulfillment_parcel(id)
);
CREATE TABLE IF NOT EXISTS fulfillment_adjustment (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0, warehouse_order_id BIGINT NOT NULL,
 member_id BIGINT NOT NULL, kind VARCHAR(10) NOT NULL, reason VARCHAR(30) NOT NULL, currency VARCHAR(3) NOT NULL,
 amount BIGINT NOT NULL, state VARCHAR(20) NOT NULL, memo VARCHAR(2000) NOT NULL,
 evidence VARCHAR(200) UNIQUE, active_payment_id VARCHAR(100) UNIQUE, completed_by VARCHAR(200), created_at DATETIME(6), completed_at DATETIME(6),
 INDEX idx_adjustment_order(warehouse_order_id)
);
CREATE TABLE IF NOT EXISTS fulfillment_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, warehouse_order_id BIGINT NOT NULL,
 action VARCHAR(40) NOT NULL, detail VARCHAR(2000) NOT NULL, actor VARCHAR(200) NOT NULL, created_at DATETIME(6),
 INDEX idx_fulfillment_event_order(warehouse_order_id,id)
);

SET @sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'fulfillment_parcel' AND column_name = 'destination' AND data_type <> 'longtext') > 0, 'ALTER TABLE fulfillment_parcel MODIFY COLUMN destination LONGTEXT NOT NULL', 'SELECT 1');
PREPARE fulfillment_destination_update FROM @sql;
EXECUTE fulfillment_destination_update;
DEALLOCATE PREPARE fulfillment_destination_update;
