package com.example.minimall.payment;
import java.math.BigDecimal;
// Only the MOCK channel reads simulateFailure; identifiers and amount come from the server.
public record RefundCommand(String refundNo,String paymentNo,String channelTradeNo,
                            BigDecimal amount,boolean simulateFailure) {}
