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
    // 通过构造方法初始化OrderController，并注入所需依赖
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // 从会话取得当前用户编号，未登录时抛出异常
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
    // 使用当前用户勾选的购物车商品和指定地址结算下单
    @PostMapping("/checkout")
    public ResponseEntity<Map<String,String>> checkout(
            @Valid @RequestBody com.example.minimall.dto.CartCheckoutRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of("orderNo",orderService.checkout(request,requireUserId(httpRequest))));
    }
    // 接收旧版单商品下单请求，返回新订单编号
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
    // 按订单号查询当前用户自己的订单详情
    @GetMapping("/{orderNo}")
    public Order findByOrderNo(
            @PathVariable("orderNo") String orderNo,
            HttpServletRequest httpRequest) {

        Long userId = requireUserId(httpRequest);
        return orderService.findByOrderNo(orderNo, userId);
    }

    // 取消当前用户自己的待支付订单并触发库存返还
    @PostMapping("/{orderNo}/cancel")
    public ResponseEntity<Void> cancel(
            @PathVariable("orderNo") String orderNo,
            HttpServletRequest httpRequest) {

        Long userId = requireUserId(httpRequest);
        orderService.cancel(orderNo, userId);

        return ResponseEntity.noContent().build();
    }
    // 校验分页参数并查询当前用户的订单列表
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