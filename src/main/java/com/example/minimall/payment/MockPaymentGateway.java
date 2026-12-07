package com.example.minimall.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.payment.channel", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    // 返回模拟渠道标识MOCK
    @Override
    public String channel() { return "MOCK"; }

    // 按指令生成模拟支付成功或失败结果，不发生真实交易
    @Override
    public PaymentResult pay(PaymentCommand command) {
        if (command.simulateFailure()) {
            return new PaymentResult(false, command.paymentNo(), command.amount(),
                    null, null, "模拟支付失败，可重新支付");
        }
        return new PaymentResult(true, command.paymentNo(), command.amount(),
                "MOCK_" + UUID.randomUUID().toString().replace("-", ""), LocalDateTime.now(), null);
    }
    // 按指令生成模拟退款成功或失败结果，不发生真实退款
    @Override
    public RefundResult refund(RefundCommand command) {
        if (command.simulateFailure()) {
            return new RefundResult(false,command.refundNo(),command.amount(),null,null,"模拟退款失败，可重试");
        }
        return new RefundResult(true,command.refundNo(),command.amount(),
                "MOCK_REFUND_"+UUID.randomUUID().toString().replace("-",""),LocalDateTime.now(),null);
    }
}
