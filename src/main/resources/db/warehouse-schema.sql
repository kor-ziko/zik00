CREATE TABLE IF NOT EXISTS warehouse_order (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 purchase_id BIGINT NULL, member_id BIGINT NOT NULL, service_type VARCHAR(20) NOT NULL,
 product_name VARCHAR(255) NOT NULL, local_tracking_number VARCHAR(100), external_order_number VARCHAR(100),
 tracking_key VARCHAR(100), external_order_key VARCHAR(100), requested_at DATETIME(6) NOT NULL,
 CONSTRAINT uk_warehouse_order_purchase UNIQUE(purchase_id),
 INDEX idx_warehouse_order_member(member_id), INDEX idx_warehouse_order_tracking(tracking_key), INDEX idx_warehouse_order_external(external_order_key)
);
CREATE TABLE IF NOT EXISTS warehouse_receipt (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
 warehouse_order_id BIGINT NULL, product_name VARCHAR(255) NOT NULL, tracking_number VARCHAR(100),
 external_order_number VARCHAR(100), memo VARCHAR(1000), quantity INT NOT NULL,
 received_at DATETIME(6) NOT NULL, dispatched_at DATETIME(6) NULL,
 INDEX idx_warehouse_receipt_order(warehouse_order_id), INDEX idx_warehouse_receipt_arrival(received_at),
 CONSTRAINT fk_warehouse_receipt_order FOREIGN KEY(warehouse_order_id) REFERENCES warehouse_order(id)
);
