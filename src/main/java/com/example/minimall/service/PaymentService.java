package com.example.minimall.service;

import com.example.minimall.dto.MockPaymentRequest;
import com.example.minimall.entity.Order;
import com.example.minimall.entity.Payment;
import com.example.minimall.exception.*;
import com.example.minimall.mapper.*;
import com.example.minimall.payment.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {
    private final AppUserMapper users;
    private final OrderMapper orders;
    private final PaymentMapper payments;
    private final PaymentGateway gateway;
    private final com.example.minimall.config.OrderExpirationProperties expiration;

    // 通过构造方法初始化PaymentService，并注入所需依赖
    public PaymentService(AppUserMapper users, OrderMapper orders, PaymentMapper payments, PaymentGateway gateway, com.example.minimall.config.OrderExpirationProperties expiration) {
        this.users = users;
        this.orders = orders;
        this.payments = payments;
        this.gateway = gateway;
        this.expiration = expiration;
    }

    // 检查订单是否存在且属于当前用户
    private Order requireOwned(Order order, Long userId) {
        if (order == null) throw new OrderNotFoundException("订单不存在");
        if (!userId.equals(order.getUserId())) throw new ForbiddenException("无权访问该订单");
        return order;
    }

    // 锁定并校验待支付订单，模拟支付并保存流水及订单状态
    @Transactional
    public Payment mockPay(String orderNo, Long userId, MockPaymentRequest request) {
        // 该接口只允许调用模拟支付渠道。
        if (!"MOCK".equals(gateway.channel())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "当前未启用模拟支付");
        }
        // 与取消订单采用相同的加锁顺序，先锁用户，再锁订单。
        if (users.lockById(userId) == null) throw new LoginFailedException("请重新登录");
        Order order = requireOwned(orders.findForPayment(orderNo), userId);
        if (Integer.valueOf(2).equals(order.getOrderStatus())) {
            Payment succeeded = payments.findSucceeded(order.getId());
            if (succeeded == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "支付记录异常，请联系管理员");
            return succeeded;
        }
        if (!Integer.valueOf(0).equals(order.getOrderStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "当前订单状态不允许支付");
        }

        if (orders.isPaymentExpired(order.getId(),expiration.getTimeoutMinutes())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"订单已超过支付期限，不能继续支付，请刷新订单");
        }
        String paymentNo = UUID.randomUUID().toString().replace("-", "");
        PaymentCommand command = new PaymentCommand(paymentNo, orderNo, order.getTotalAmount(),
                request.getOutcome() == MockPaymentRequest.Outcome.FAILURE);


        PaymentResult result = gateway.pay(command);
        if (result == null || !paymentNo.equals(result.paymentNo()) || result.amount() == null
                || order.getTotalAmount().compareTo(result.amount()) != 0
                || (result.succeeded() && (result.channelTradeNo() == null
                    || result.channelTradeNo().isBlank() || result.paidTime() == null))) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "支付渠道返回异常，请查询订单确认结果");
        }

        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderId(order.getId());
        payment.setAmount(order.getTotalAmount());
        payment.setChannel(gateway.channel());
        payment.setStatus(result.succeeded() ? "SUCCEEDED" : "FAILED");
        if (result.succeeded()) {
            payment.setChannelTradeNo(result.channelTradeNo());
            payment.setPaidTime(result.paidTime());
        } else {
            payment.setFailureReason(result.failureReason() == null ? "模拟支付失败" : result.failureReason());
        }
        payments.insert(payment);
        if (result.succeeded() && orders.markPaid(order.getId(),expiration.getTimeoutMinutes()) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "订单已超时或状态发生变化，请查询订单确认结果");
        }
        return payments.findLatest(order.getId());
    }

    // 检查订单归属后查询该订单的全部支付流水
    @Transactional(readOnly = true)
    public List<Payment> findHistory(String orderNo, Long userId) {
        Order order = requireOwned(orders.findByOrderNo(orderNo), userId);
        return payments.findByOrderId(order.getId());
    }
}
