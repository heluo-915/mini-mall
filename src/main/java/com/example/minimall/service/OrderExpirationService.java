package com.example.minimall.service;

import com.example.minimall.config.OrderExpirationProperties;
import com.example.minimall.entity.Order;
import com.example.minimall.mapper.AppUserMapper;
import com.example.minimall.mapper.OrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderExpirationService {
    private final OrderMapper orders;
    private final AppUserMapper users;
    private final OrderInventoryService inventory;
    private final OrderExpirationProperties properties;

    // 通过构造方法初始化OrderExpirationService，并注入所需依赖
    public OrderExpirationService(OrderMapper orders, AppUserMapper users,
                                  OrderInventoryService inventory, OrderExpirationProperties properties) {
        this.orders = orders;
        this.users = users;
        this.inventory = inventory;
        this.properties = properties;
    }

    // 调度器通过 Spring 代理逐单调用，在独立事务中关闭待支付的超时订单并归还库存
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean closeIfExpired(String orderNo) {
        Order initial = orders.findByOrderNo(orderNo);
        if (initial == null) return false;
        // 与支付、主动取消和退款保持相同的加锁顺序，先锁用户，再锁订单。
        if (users.lockById(initial.getUserId()) == null) return false;
        Order order = orders.findForPayment(orderNo);
        if (order == null || !Integer.valueOf(0).equals(order.getOrderStatus())) return false;
        if (orders.cancelExpired(order.getId(), properties.getTimeoutMinutes()) != 1) return false;
        inventory.restore(order);
        return true;
    }
}
