-- Additive and repeatable: preserve existing orders and statuses.
SET @mini_mall_timeout_sql = IF(
 EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='orders' AND column_name='cancel_reason'),
 'SELECT 1',
 'ALTER TABLE orders ADD COLUMN cancel_reason VARCHAR(30) NULL'
);
PREPARE mini_mall_timeout_stmt FROM @mini_mall_timeout_sql;
EXECUTE mini_mall_timeout_stmt;
DEALLOCATE PREPARE mini_mall_timeout_stmt;
SET @mini_mall_timeout_sql = IF(
 EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='orders' AND index_name='idx_orders_expiration'),
 'SELECT 1',
 'ALTER TABLE orders ADD INDEX idx_orders_expiration(order_status,create_time,id)'
);
PREPARE mini_mall_timeout_stmt FROM @mini_mall_timeout_sql;
EXECUTE mini_mall_timeout_stmt;
DEALLOCATE PREPARE mini_mall_timeout_stmt;
