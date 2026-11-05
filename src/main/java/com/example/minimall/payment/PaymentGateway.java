package com.example.minimall.payment;

public interface PaymentGateway {
    String channel();
    PaymentResult pay(PaymentCommand command);
    RefundResult refund(RefundCommand command);
}
