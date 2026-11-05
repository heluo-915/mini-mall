package com.example.minimall.controller;

import com.example.minimall.dto.OrderCreateRequest;
import com.example.minimall.entity.Order;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.minimall.dto.OrderPageResponse;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    private Long requireUserId(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);

        if (session == null) {
            throw new LoginFailedException("请先登录");
        }

        Long userId = (Long) session.getAttribute("LOGIN_USER_ID");

        if (userId == null) {
            throw new LoginFailedException("请先登录");
        }

        return userId;
    }
    @PostMapping("/checkout")
    public ResponseEntity<Map<String,String>> checkout(
            @Valid @RequestBody com.example.minimall.dto.CartCheckoutRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of("orderNo",orderService.checkout(request,requireUserId(httpRequest))));
    }
    @PostMapping
    public ResponseEntity<Map<String, String>> create(
            @Valid @RequestBody OrderCreateRequest request,
            HttpServletRequest httpRequest) {

        HttpSession session = httpRequest.getSession(false);

        if (session == null) {
            throw new LoginFailedException("请先登录");
        }
        Long userId = requireUserId(httpRequest);

        if (userId == null) {
            throw new LoginFailedException("请先登录");
        }

        String orderNo = orderService.create(request, userId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("orderNo", orderNo));
    }
    @GetMapping("/{orderNo}")
    public Order findByOrderNo(
            @PathVariable("orderNo") String orderNo,
            HttpServletRequest httpRequest) {

        Long userId = requireUserId(httpRequest);
        return orderService.findByOrderNo(orderNo, userId);
    }

    @PostMapping("/{orderNo}/cancel")
    public ResponseEntity<Void> cancel(
            @PathVariable("orderNo") String orderNo,
            HttpServletRequest httpRequest) {

        Long userId = requireUserId(httpRequest);
        orderService.cancel(orderNo, userId);

        return ResponseEntity.noContent().build();
    }
    @GetMapping("/my")
    public OrderPageResponse findMyOrders(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest request) {

        Long userId = requireUserId(request);

        if (pageNum < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "页码不能小于1"
            );
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "每页条数须为1到100"
            );
        }

        return orderService.findMyOrders(userId, pageNum, pageSize);
    }
}