package com.example.minimall.controller;
import com.example.minimall.dto.*;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/orders")
public class AdminOrderController {
    private final OrderService orders;
    public AdminOrderController(OrderService orders) { this.orders=orders; }
    private Long userId(HttpServletRequest request) {
        var session=request.getSession(false);
        if(session==null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long id))
            throw new LoginFailedException("请先登录");
        return id;
    }
    @GetMapping
    public OrderPageResponse page(@RequestParam(defaultValue="1") int pageNum,
            @RequestParam(defaultValue="10") int pageSize,
            @RequestParam(defaultValue="") String orderNo,
            @RequestParam(required=false) Long userId,
            @RequestParam(defaultValue="") String username,
            @RequestParam(required=false) Integer status,HttpServletRequest request) {
        return orders.findAdminPage(userId(request),pageNum,pageSize,orderNo,userId,username,status);
    }
    @GetMapping("/{orderNo}")
    public AdminOrderDetailResponse detail(@PathVariable("orderNo") String no,HttpServletRequest request) {
        return orders.findAdminDetail(userId(request),no);
    }
}
