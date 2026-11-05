-- Additive migration. Order: 3 refund pending/processing, 4 refunded.
CREATE TABLE IF NOT EXISTS refund_request (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 request_no VARCHAR(32) NOT NULL,
 order_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 payment_id BIGINT NOT NULL,
 amount DECIMAL(10,2) NOT NULL,
 reason VARCHAR(500) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 review_remark VARCHAR(500) NULL,
 reviewer_id BIGINT NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 review_time DATETIME NULL,
 refund_time DATETIME NULL,
 active_order_id BIGINT GENERATED ALWAYS AS
   (CASE WHEN status IN ('PENDING','APPROVED','REFUNDED') THEN order_id ELSE NULL END) STORED,
 UNIQUE KEY uk_refund_request_no(request_no),
 UNIQUE KEY uk_refund_active_order(active_order_id),
 KEY idx_refund_request_user(user_id,id),
 KEY idx_refund_request_status(status,id),
 CONSTRAINT fk_refund_request_order FOREIGN KEY(order_id) REFERENCES orders(id),
 CONSTRAINT fk_refund_request_user FOREIGN KEY(user_id) REFERENCES app_user(id),
 CONSTRAINT fk_refund_request_payment FOREIGN KEY(payment_id) REFERENCES payment(id),
 CONSTRAINT ck_refund_request_status CHECK(status IN ('PENDING','APPROVED','REJECTED','REFUNDED')),
 CONSTRAINT ck_refund_request_amount CHECK(amount>0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS refund_payment (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 refund_no VARCHAR(32) NOT NULL,
 request_id BIGINT NOT NULL,
 order_id BIGINT NOT NULL,
 payment_id BIGINT NOT NULL,
 amount DECIMAL(10,2) NOT NULL,
 channel VARCHAR(20) NOT NULL,
 status VARCHAR(20) NOT NULL,
 channel_refund_no VARCHAR(64) NULL,
 failure_reason VARCHAR(200) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 refund_time DATETIME NULL,
 successful_payment_id BIGINT GENERATED ALWAYS AS
   (CASE WHEN status='SUCCEEDED' THEN payment_id ELSE NULL END) STORED,
 UNIQUE KEY uk_refund_no(refund_no),
 UNIQUE KEY uk_refund_channel_no(channel,channel_refund_no),
 UNIQUE KEY uk_refund_successful_payment(successful_payment_id),
 KEY idx_refund_payment_request(request_id,id),
 CONSTRAINT fk_refund_payment_request FOREIGN KEY(request_id) REFERENCES refund_request(id),
 CONSTRAINT fk_refund_payment_order FOREIGN KEY(order_id) REFERENCES orders(id),
 CONSTRAINT fk_refund_payment_payment FOREIGN KEY(payment_id) REFERENCES payment(id),
 CONSTRAINT ck_refund_payment_amount CHECK(amount>0),
 CONSTRAINT ck_refund_payment_status CHECK(status IN ('SUCCEEDED','FAILED')),
 CONSTRAINT ck_refund_payment_result CHECK(
   (status='SUCCEEDED' AND channel_refund_no IS NOT NULL AND refund_time IS NOT NULL)
   OR (status='FAILED' AND channel_refund_no IS NULL AND refund_time IS NULL))
) ENGINE=InnoDB;
