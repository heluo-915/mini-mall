package com.example.minimall.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// 记录支付网关返回的结果，后端据此判断模拟支付是否成功。
public record PaymentResult(boolean succeeded, String paymentNo, BigDecimal amount,
                            String channelTradeNo, LocalDateTime paidTime, String failureReason) {}
