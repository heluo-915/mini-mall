package com.example.minimall.payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record RefundResult(boolean succeeded,String refundNo,BigDecimal amount,
                           String channelRefundNo,LocalDateTime refundTime,String failureReason) {}
