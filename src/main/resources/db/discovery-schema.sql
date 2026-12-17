CREATE TABLE IF NOT EXISTS discovery_product (
 id VARCHAR(80) NOT NULL PRIMARY KEY, owner_id BIGINT NULL, country VARCHAR(2) NOT NULL,
 mall VARCHAR(80) NOT NULL, detail_json LONGTEXT NOT NULL, image_signature VARCHAR(2000),
 manual BOOLEAN NOT NULL DEFAULT FALSE, checked_at DATETIME(6) NOT NULL,
 INDEX idx_discovery_public(country,owner_id,checked_at)
);
CREATE TABLE IF NOT EXISTS search_history (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, owner_id BIGINT NOT NULL, kind VARCHAR(10) NOT NULL,
 query_text VARCHAR(2000) NOT NULL, product_id VARCHAR(80), image_signature VARCHAR(2000), created_at DATETIME(6) NOT NULL,
 INDEX idx_search_history_owner(owner_id,created_at)
);
CREATE TABLE IF NOT EXISTS discovery_image (
 id VARCHAR(36) NOT NULL PRIMARY KEY, owner_id BIGINT NOT NULL, content LONGBLOB NOT NULL
);

CREATE TABLE IF NOT EXISTS comparison_review (fingerprint VARCHAR(64) NOT NULL PRIMARY KEY,version BIGINT NOT NULL DEFAULT 0,costs_json LONGTEXT NOT NULL,evidence VARCHAR(1500) NOT NULL,reviewer VARCHAR(200) NOT NULL,checked_at DATETIME(6) NOT NULL,expires_at DATETIME(6) NOT NULL);

CREATE TABLE IF NOT EXISTS member_reward_entitlement (purchase_id BIGINT NOT NULL PRIMARY KEY,member_id BIGINT NOT NULL,rate DECIMAL(12,4) NOT NULL,entitled BIGINT NOT NULL,unrecovered BIGINT NOT NULL DEFAULT 0,updated_at DATETIME(6) NOT NULL,INDEX idx_reward_entitlement_member(member_id));

CREATE TABLE IF NOT EXISTS integration_runtime_settings (setting_key VARCHAR(80) NOT NULL PRIMARY KEY,ciphertext LONGTEXT,use_environment BOOLEAN NOT NULL DEFAULT FALSE,version BIGINT NOT NULL DEFAULT 1,updated_by VARCHAR(200) NOT NULL,updated_at DATETIME(6) NOT NULL);
