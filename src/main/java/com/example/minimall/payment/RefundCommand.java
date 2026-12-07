package com.example.minimall.payment;
import java.math.BigDecimal;
// 退款单号、支付标识和退款金额由后端提供，simulateFailure 由模拟渠道读取。
public record RefundCommand(String refundNo,String paymentNo,String channelTradeNo,
                            BigDecimal amount,boolean simulateFailure) {}
