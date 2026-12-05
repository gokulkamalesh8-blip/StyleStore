-- Flyway V4: Coupons, back-in-stock subscriptions, and order coupon/guest columns (MySQL 5.5 compatible)

CREATE TABLE IF NOT EXISTS coupons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    discount_type VARCHAR(20) NOT NULL DEFAULT 'PERCENT',
    discount_value DECIMAL(10,2) NOT NULL,
    min_order_amount DECIMAL(10,2) DEFAULT 0.00,
    max_discount_amount DECIMAL(10,2) NULL,
    usage_limit INT NULL,
    used_count INT NOT NULL DEFAULT 0,
    expires_at DATETIME NULL,
    active TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS stock_alert_subscriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    email VARCHAR(180) NOT NULL,
    size VARCHAR(40) NULL,
    color VARCHAR(60) NULL,
    notified TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL
);

DROP PROCEDURE IF EXISTS add_order_col_v4;
CREATE PROCEDURE add_order_col_v4(IN col_name VARCHAR(64), IN col_def VARCHAR(128))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'customer_orders'
          AND COLUMN_NAME = col_name
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE customer_orders ADD COLUMN ', col_name, ' ', col_def);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END;

CALL add_order_col_v4('coupon_code', 'VARCHAR(40) NULL');
CALL add_order_col_v4('discount_amount', 'DECIMAL(10,2) DEFAULT 0.00');
CALL add_order_col_v4('guest_email', 'VARCHAR(180) NULL');

DROP PROCEDURE IF EXISTS add_order_col_v4;
