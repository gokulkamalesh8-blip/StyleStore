-- Performance indexes on category_id, user_id, order status, and created_at / order_date
-- MySQL 5.5 compatible stored procedure checking INFORMATION_SCHEMA.STATISTICS first.

DROP PROCEDURE IF EXISTS add_perf_index;
CREATE PROCEDURE add_perf_index(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_column VARCHAR(128)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND INDEX_NAME = p_index
    ) THEN
        SET @ddl = CONCAT('CREATE INDEX ', p_index, ' ON ', p_table, ' (', p_column, ')');
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END;

CALL add_perf_index('products', 'idx_products_category_id', 'category_id');
CALL add_perf_index('products', 'idx_products_created_at', 'created_at');
CALL add_perf_index('customer_orders', 'idx_orders_user_id', 'user_id');
CALL add_perf_index('customer_orders', 'idx_orders_status', 'status');
CALL add_perf_index('customer_orders', 'idx_orders_order_date', 'order_date');

DROP PROCEDURE IF EXISTS add_perf_index;
