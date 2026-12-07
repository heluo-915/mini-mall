package com.example.minimall.config;

import com.example.minimall.mapper.OrderMapper;
import com.example.minimall.service.OrderExpirationService;
import com.example.minimall.scheduling.OrderExpirationScheduler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name="app.order.expiration.enabled",havingValue="true",matchIfMissing=true)
public class OrderExpirationSchedulingConfig {
    // 装配超时订单扫描任务所需的调度组件
    @Bean
    public OrderExpirationScheduler orderExpirationScheduler(OrderMapper orders,
            OrderExpirationService expiration,OrderExpirationProperties properties) {
        return new OrderExpirationScheduler(orders,expiration,properties);
    }
}
