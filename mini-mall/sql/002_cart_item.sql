-- 购物车不保存成交价格，不预留库存；同一用户同一商品只保留一行。
CREATE TABLE IF NOT EXISTS cart_item (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    is_checked TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_cart_user_product (user_id, product_id),
    KEY idx_cart_user (user_id, id),
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES app_user(id),
    CONSTRAINT chk_cart_quantity CHECK (quantity BETWEEN 1 AND 999),
    CONSTRAINT chk_cart_checked CHECK (is_checked IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
