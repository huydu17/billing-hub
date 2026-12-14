/*
 * ==============================================================================
 * FLYWAY V3 MIGRATION: ADD TAX COLUMNS TO INVOICE_ITEMS
 * Matches InvoiceItem.java (tax_rate, tax_amount) so Hibernate ddl-auto=validate
 * passes cleanly on both fresh Docker MySQL instances and existing dev databases.
 * ==============================================================================
 */

SET @db_name = DATABASE();

-- 1. Add tax_rate if not exists
SET @has_tax_rate = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'invoice_items'
      AND COLUMN_NAME = 'tax_rate'
);
SET @sql_tax_rate = IF(
    @has_tax_rate = 0,
    'ALTER TABLE invoice_items ADD COLUMN tax_rate DECIMAL(5, 2) DEFAULT NULL AFTER amount',
    'SELECT 1'
);
PREPARE stmt_tax_rate FROM @sql_tax_rate;
EXECUTE stmt_tax_rate;
DEALLOCATE PREPARE stmt_tax_rate;

-- 2. Add tax_amount if not exists
SET @has_tax_amount = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'invoice_items'
      AND COLUMN_NAME = 'tax_amount'
);
SET @sql_tax_amount = IF(
    @has_tax_amount = 0,
    'ALTER TABLE invoice_items ADD COLUMN tax_amount DECIMAL(15, 2) DEFAULT NULL AFTER tax_rate',
    'SELECT 1'
);
PREPARE stmt_tax_amount FROM @sql_tax_amount;
EXECUTE stmt_tax_amount;
DEALLOCATE PREPARE stmt_tax_amount;
