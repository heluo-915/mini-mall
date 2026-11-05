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

    public PaymentController(PaymentService service) { this.service = service; }

    private Long requireUserId(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session == null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long userId)) {
            throw new LoginFailedException("请先登录");
        }
        return userId;
    }

    @PostMapping("/mock")
    public Payment mockPay(@PathVariable("orderNo") String orderNo,
                           @Valid @RequestBody MockPaymentRequest body, HttpServletRequest request) {
        return service.mockPay(orderNo, requireUserId(request), body);
    }

    @GetMapping
    public List<Payment> history(@PathVariable("orderNo") String orderNo, HttpServletRequest request) {
        return service.findHistory(orderNo, requireUserId(request));
    }
}
