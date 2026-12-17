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

-- Multiple references are globally unique within each number type.
CREATE TABLE IF NOT EXISTS warehouse_order_reference (warehouse_order_id BIGINT NOT NULL, reference_key VARCHAR(102) NOT NULL, PRIMARY KEY(warehouse_order_id,reference_key), CONSTRAINT uk_warehouse_reference UNIQUE(reference_key), CONSTRAINT fk_warehouse_reference_order FOREIGN KEY(warehouse_order_id) REFERENCES warehouse_order(id));
-- Retire Japan-to-Korea waybills. Preserve any historical values before removing active columns.
CREATE TABLE IF NOT EXISTS warehouse_retired_domestic_waybill (warehouse_order_id BIGINT NOT NULL PRIMARY KEY, waybill VARCHAR(100), waybill_key VARCHAR(100), carrier VARCHAR(30), issued_at DATETIME(6), archived_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6));
SET @retired_col_0 = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_waybill')>0,'domestic_waybill','NULL');
SET @retired_col_1 = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_waybill_key')>0,'domestic_waybill_key','NULL');
SET @retired_col_2 = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_carrier')>0,'domestic_carrier','NULL');
SET @retired_col_3 = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_waybill_issued_at')>0,'domestic_waybill_issued_at','NULL');
SET @warehouse_migration = CONCAT('INSERT IGNORE INTO warehouse_retired_domestic_waybill(warehouse_order_id,waybill,waybill_key,carrier,issued_at) SELECT id,',@retired_col_0,',',@retired_col_1,',',@retired_col_2,',',@retired_col_3,' FROM warehouse_order WHERE ',@retired_col_0,' IS NOT NULL OR ',@retired_col_1,' IS NOT NULL OR ',@retired_col_2,' IS NOT NULL OR ',@retired_col_3,' IS NOT NULL');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
SET @warehouse_migration = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_waybill')>0,'ALTER TABLE warehouse_order DROP COLUMN domestic_waybill','SELECT 1');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
SET @warehouse_migration = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_waybill_key')>0,'ALTER TABLE warehouse_order DROP COLUMN domestic_waybill_key','SELECT 1');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
SET @warehouse_migration = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_carrier')>0,'ALTER TABLE warehouse_order DROP COLUMN domestic_carrier','SELECT 1');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
SET @warehouse_migration = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_order' AND column_name='domestic_waybill_issued_at')>0,'ALTER TABLE warehouse_order DROP COLUMN domestic_waybill_issued_at','SELECT 1');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
SET @warehouse_migration = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_receipt' AND column_name='receiving_completed_at')=0,'ALTER TABLE warehouse_receipt ADD COLUMN receiving_completed_at DATETIME(6) NULL','SELECT 1');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
SET @warehouse_migration = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='warehouse_receipt' AND column_name='no_data_registered_at')=0,'ALTER TABLE warehouse_receipt ADD COLUMN no_data_registered_at DATETIME(6) NULL','SELECT 1');
PREPARE warehouse_stmt FROM @warehouse_migration;
EXECUTE warehouse_stmt;
DEALLOCATE PREPARE warehouse_stmt;
ALTER TABLE warehouse_order MODIFY local_tracking_number VARCHAR(2000), MODIFY external_order_number VARCHAR(2000);
UPDATE warehouse_receipt SET no_data_registered_at=received_at WHERE no_data_registered_at IS NULL AND warehouse_order_id IS NULL;
UPDATE warehouse_receipt SET receiving_completed_at=received_at WHERE warehouse_order_id IS NOT NULL AND receiving_completed_at IS NULL;
INSERT INTO warehouse_order_reference(warehouse_order_id,reference_key) SELECT MIN(id),CONCAT('T:',tracking_key) FROM warehouse_order WHERE tracking_key IS NOT NULL AND tracking_key<>'' GROUP BY tracking_key HAVING COUNT(*)=1 AND NOT EXISTS (SELECT 1 FROM warehouse_order_reference r WHERE r.reference_key=CONCAT('T:',warehouse_order.tracking_key));
INSERT INTO warehouse_order_reference(warehouse_order_id,reference_key) SELECT MIN(id),CONCAT('O:',external_order_key) FROM warehouse_order WHERE external_order_key IS NOT NULL AND external_order_key<>'' GROUP BY external_order_key HAVING COUNT(*)=1 AND NOT EXISTS (SELECT 1 FROM warehouse_order_reference r WHERE r.reference_key=CONCAT('O:',warehouse_order.external_order_key));
