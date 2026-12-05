-- Add optimistic locking version column to product_variants
-- MySQL 5.5 compatible: uses conditional procedure to avoid duplicate-column errors
DROP PROCEDURE IF EXISTS add_version_column;
CREATE PROCEDURE add_version_column()
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'product_variants'
      AND COLUMN_NAME = 'version'
  ) THEN
    ALTER TABLE product_variants ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
  END IF;
END;
CALL add_version_column();
DROP PROCEDURE IF EXISTS add_version_column;
