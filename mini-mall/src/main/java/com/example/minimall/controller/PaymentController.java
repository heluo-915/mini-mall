package com.example.minimall.controller;

import com.example.minimall.dto.MockPaymentRequest;
import com.example.minimall.entity.Payment;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/orders/{orderNo}/payments")
public class PaymentController {
    private final PaymentService service;

    // 通过构造方法初始化PaymentController，并注入所需依赖
    public PaymentController(PaymentService service) { this.service = service; }

    // 读取当前会话的用户编号，未登录时抛出异常
    private Long requireUserId(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session == null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long userId)) {
            throw new LoginFailedException("请先登录");
        }
        return userId;
    }

    // 为当前用户的订单发起模拟支付，不产生真实扣款
    @PostMapping("/mock")
    public Payment mockPay(@PathVariable("orderNo") String orderNo,
                           @Valid @RequestBody MockPaymentRequest body, HttpServletRequest request) {
        return service.mockPay(orderNo, requireUserId(request), body);
    }

    // 查询当前用户指定订单的支付流水
    @GetMapping
    public List<Payment> history(@PathVariable("orderNo") String orderNo, HttpServletRequest request) {
        return service.findHistory(orderNo, requireUserId(request));
    }
}
