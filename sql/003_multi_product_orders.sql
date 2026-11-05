-- Additive migration: historical orders remain unchanged.
CREATE TABLE IF NOT EXISTS order_item (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 order_id BIGINT NOT NULL,
 product_id BIGINT NOT NULL,
 product_name VARCHAR(100) NOT NULL,
 product_price DECIMAL(10,2) NOT NULL,
 buy_num INT NOT NULL,
 line_amount DECIMAL(10,2) NOT NULL,
 UNIQUE KEY uk_order_item_product(order_id,product_id),
 CONSTRAINT fk_order_item_order FOREIGN KEY(order_id) REFERENCES orders(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS order_shipping_address (
 order_id BIGINT NOT NULL PRIMARY KEY,
 receiver_name VARCHAR(50) NOT NULL,
 receiver_phone VARCHAR(20) NOT NULL,
 province VARCHAR(50) NOT NULL,
 city VARCHAR(50) NOT NULL,
 district VARCHAR(50) NOT NULL,
 detail_address VARCHAR(200) NOT NULL,
 CONSTRAINT fk_shipping_order FOREIGN KEY(order_id) REFERENCES orders(id)
) ENGINE=InnoDB;
