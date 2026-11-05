package com.example.minimall.payment;

import java.math.BigDecimal;

// Identifiers and amount are created on the server. simulateFailure is only for MOCK testing.
public record PaymentCommand(String paymentNo, String orderNo, BigDecimal amount,
                             boolean simulateFailure) {}
