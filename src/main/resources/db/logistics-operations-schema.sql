CREATE TABLE IF NOT EXISTS logistics_expected_quantity (
 warehouse_order_id BIGINT PRIMARY KEY, quantity INT NOT NULL, version BIGINT NOT NULL DEFAULT 0,
 updated_at DATETIME(6) NOT NULL, actor VARCHAR(200) NOT NULL
);
CREATE TABLE IF NOT EXISTS logistics_photo (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, receipt_id BIGINT NOT NULL, receipt_version BIGINT NOT NULL,
 content_cipher LONGTEXT NOT NULL, caption VARCHAR(200) NOT NULL, actor VARCHAR(200) NOT NULL,
 created_at DATETIME(6) NOT NULL, INDEX idx_logistics_photo_receipt(receipt_id,id)
);
CREATE TABLE IF NOT EXISTS logistics_case (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, warehouse_order_id BIGINT NOT NULL, member_id BIGINT NOT NULL,
 kind VARCHAR(20) NOT NULL, state VARCHAR(30) NOT NULL, version BIGINT NOT NULL DEFAULT 0,
 request_cipher LONGTEXT NOT NULL, note_cipher LONGTEXT NOT NULL,
 fee_adjustment_id BIGINT NULL, refund_adjustment_id BIGINT NULL, refund_required BOOLEAN NOT NULL DEFAULT TRUE,
 replacement_order_id BIGINT NULL, created_at DATETIME(6) NOT NULL, updated_at DATETIME(6) NOT NULL,
 INDEX idx_logistics_case_order(warehouse_order_id,state), INDEX idx_logistics_case_member(member_id,id)
);
CREATE TABLE IF NOT EXISTS logistics_case_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, case_id BIGINT NOT NULL, state VARCHAR(30) NOT NULL,
 detail_cipher LONGTEXT NOT NULL, actor VARCHAR(200) NOT NULL, created_at DATETIME(6) NOT NULL,
 INDEX idx_logistics_case_event(case_id,id)
);
CREATE TABLE IF NOT EXISTS logistics_dispatch_label (
 parcel_id BIGINT PRIMARY KEY, carrier VARCHAR(100) NOT NULL, tracking_number VARCHAR(100) NOT NULL,
 tracking_key VARCHAR(100) NOT NULL UNIQUE, version BIGINT NOT NULL DEFAULT 0,
 parcel_version BIGINT NOT NULL, updated_at DATETIME(6) NOT NULL, actor VARCHAR(200) NOT NULL
);
CREATE TABLE IF NOT EXISTS logistics_scan_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, parcel_id BIGINT NOT NULL, tracking_number VARCHAR(100) NOT NULL,
 actor VARCHAR(200) NOT NULL, created_at DATETIME(6) NOT NULL, UNIQUE KEY uk_logistics_scan_parcel(parcel_id)
);
CREATE TABLE IF NOT EXISTS logistics_dispatch_claim (
 tracking_key VARCHAR(100) PRIMARY KEY, parcel_id BIGINT NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS logistics_delay_policy (
 id INT PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0, arrival_days INT NOT NULL,
 inspection_days INT NOT NULL, dispatch_days INT NOT NULL, case_days INT NOT NULL
);
INSERT IGNORE INTO logistics_delay_policy(id,version,arrival_days,inspection_days,dispatch_days,case_days) VALUES(1,0,5,2,3,3);
