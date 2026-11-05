package com.example.minimall.service;

import com.example.minimall.entity.*;
import com.example.minimall.exception.OrderCancelException;
import com.example.minimall.mapper.OrderDetailMapper;
import com.example.minimall.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class OrderInventoryService {
    private final OrderDetailMapper details;
    private final ProductMapper products;
    public OrderInventoryService(OrderDetailMapper details,ProductMapper products) {
        this.details=details; this.products=products;
    }
    // Cancellation status and all stock restoration must share the caller's transaction.
    @Transactional(propagation=Propagation.MANDATORY)
    public void restore(Order order) {
        List<OrderItem> items=details.findItems(order.getId());
        if(items.isEmpty()) {
            OrderItem old=new OrderItem(); old.setProductId(order.getProductId()); old.setBuyNum(order.getBuyNum());
            items=List.of(old);
        }
        for(OrderItem item:items.stream().sorted(Comparator.comparing(OrderItem::getProductId)).toList()) {
            if(products.restoreStock(item.getProductId(),item.getBuyNum())!=1)
                throw new OrderCancelException("返还库存失败，关闭订单未完成");
        }
    }
}
