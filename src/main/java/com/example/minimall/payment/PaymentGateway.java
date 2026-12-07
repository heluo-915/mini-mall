package com.example.minimall.payment;

public interface PaymentGateway {
    // 返回该支付网关使用的渠道标识
    String channel();
    // 约定网关接收支付指令并返回支付结果的接口
    PaymentResult pay(PaymentCommand command);
    // 约定网关接收退款指令并返回退款结果的接口
    RefundResult refund(RefundCommand command);
}
