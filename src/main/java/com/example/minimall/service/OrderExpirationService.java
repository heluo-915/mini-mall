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
    public OrderExpirationService(OrderMapper orders,AppUserMapper users,
            OrderInventoryService inventory,OrderExpirationProperties properties) {
        this.orders=orders; this.users=users; this.inventory=inventory; this.properties=properties;
    }
    // Invoked through the Spring proxy once per order; one failure cannot undo other orders.
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public boolean closeIfExpired(String orderNo) {
        Order initial=orders.findByOrderNo(orderNo);
        if(initial==null) return false;
        // Match the lock order of payment, cancellation and refunds.
        if(users.lockById(initial.getUserId())==null) return false;
        Order order=orders.findForPayment(orderNo);
        if(order==null || !Integer.valueOf(0).equals(order.getOrderStatus())) return false;
        if(orders.cancelExpired(order.getId(),properties.getTimeoutMinutes())!=1) return false;
        inventory.restore(order);
        return true;
    }
}
