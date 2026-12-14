-- 在后端项目根目录使用 MySQL 命令行客户端执行此脚本。
-- 初始化空的演示数据库，既有本地数据单独保留。
CREATE DATABASE IF NOT EXISTS mini_mall CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE mini_mall;
SOURCE sql/000_core_schema.sql;
SOURCE sql/001_user_address.sql;
SOURCE sql/002_cart_item.sql;
SOURCE sql/003_multi_product_orders.sql;
SOURCE sql/004_payment.sql;
SOURCE sql/005_refund.sql;
SOURCE sql/006_order_expiration.sql;
