-- Run from the backend project root using the MySQL command-line client.
-- This creates an empty demo schema; it does not import current local data.
CREATE DATABASE IF NOT EXISTS mini_mall CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE mini_mall;
SOURCE sql/000_core_schema.sql;
SOURCE sql/001_user_address.sql;
SOURCE sql/002_cart_item.sql;
SOURCE sql/003_multi_product_orders.sql;
SOURCE sql/004_payment.sql;
SOURCE sql/005_refund.sql;
SOURCE sql/006_order_expiration.sql;
