package com.example.minimall.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// A gateway result, never a payment-success claim submitted by the browser.
public record PaymentResult(boolean succeeded, String paymentNo, BigDecimal amount,
                            String channelTradeNo, LocalDateTime paidTime, String failureReason) {}
