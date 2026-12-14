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
    // 通过构造方法初始化AdminOrderController，并注入所需依赖
    public AdminOrderController(OrderService orders) { this.orders=orders; }
    // 取得当前会话的用户编号，未登录时拒绝访问
    private Long userId(HttpServletRequest request) {
        var session=request.getSession(false);
        if(session==null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long id))
            throw new LoginFailedException("请先登录");
        return id;
    }
    // 接收筛选与分页条件，交由服务校验管理员权限并查询订单
    @GetMapping
    public OrderPageResponse page(@RequestParam(defaultValue="1") int pageNum,
            @RequestParam(defaultValue="10") int pageSize,
            @RequestParam(defaultValue="") String orderNo,
            @RequestParam(required=false) Long userId,
            @RequestParam(defaultValue="") String username,
            @RequestParam(required=false) Integer status,HttpServletRequest request) {
        return orders.findAdminPage(userId(request),pageNum,pageSize,orderNo,userId,username,status);
    }
    // 查询指定订单的管理员详情，包括支付和退款记录
    @GetMapping("/{orderNo}")
    public AdminOrderDetailResponse detail(@PathVariable("orderNo") String no,HttpServletRequest request) {
        return orders.findAdminDetail(userId(request),no);
    }
}
