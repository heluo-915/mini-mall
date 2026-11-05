package com.example.minimall.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.payment.channel", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    @Override
    public String channel() { return "MOCK"; }

    @Override
    public PaymentResult pay(PaymentCommand command) {
        if (command.simulateFailure()) {
            return new PaymentResult(false, command.paymentNo(), command.amount(),
                    null, null, "模拟支付失败，可重新支付");
        }
        return new PaymentResult(true, command.paymentNo(), command.amount(),
                "MOCK_" + UUID.randomUUID().toString().replace("-", ""), LocalDateTime.now(), null);
    }
    @Override
    public RefundResult refund(RefundCommand command) {
        if (command.simulateFailure()) {
            return new RefundResult(false,command.refundNo(),command.amount(),null,null,"模拟退款失败，可重试");
        }
        return new RefundResult(true,command.refundNo(),command.amount(),
                "MOCK_REFUND_"+UUID.randomUUID().toString().replace("-",""),LocalDateTime.now(),null);
    }
}
