-- Additive migration. Order states: 0 unpaid, 1 cancelled, 2 paid.
CREATE TABLE IF NOT EXISTS payment (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 payment_no VARCHAR(32) NOT NULL,
 order_id BIGINT NOT NULL,
 amount DECIMAL(10,2) NOT NULL,
 channel VARCHAR(20) NOT NULL,
 status VARCHAR(20) NOT NULL,
 channel_trade_no VARCHAR(64) NULL,
 failure_reason VARCHAR(200) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 paid_time DATETIME NULL,
 successful_order_id BIGINT GENERATED ALWAYS AS
   (CASE WHEN status='SUCCEEDED' THEN order_id ELSE NULL END) STORED,
 UNIQUE KEY uk_payment_no(payment_no),
 UNIQUE KEY uk_payment_channel_trade(channel,channel_trade_no),
 UNIQUE KEY uk_payment_successful_order(successful_order_id),
 KEY idx_payment_order(order_id,id),
 CONSTRAINT fk_payment_order FOREIGN KEY(order_id) REFERENCES orders(id),
 CONSTRAINT ck_payment_amount CHECK(amount>0),
 CONSTRAINT ck_payment_status CHECK(status IN ('SUCCEEDED','FAILED')),
 CONSTRAINT ck_payment_result CHECK(
   (status='SUCCEEDED' AND channel_trade_no IS NOT NULL AND paid_time IS NOT NULL)
   OR (status='FAILED' AND channel_trade_no IS NULL AND paid_time IS NULL))
) ENGINE=InnoDB;
