package com.example.minimall.payment;

import java.math.BigDecimal;

// 支付单号、订单号和金额由后端提供，simulateFailure 用于触发模拟支付失败。
public record PaymentCommand(String paymentNo, String orderNo, BigDecimal amount,
                             boolean simulateFailure) {}
