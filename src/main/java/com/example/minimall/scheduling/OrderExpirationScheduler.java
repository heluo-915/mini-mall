package com.example.minimall.scheduling;

import com.example.minimall.config.OrderExpirationProperties;
import com.example.minimall.entity.Order;
import com.example.minimall.mapper.OrderMapper;
import com.example.minimall.service.OrderExpirationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.List;

public class OrderExpirationScheduler {
    private static final Logger log=LoggerFactory.getLogger(OrderExpirationScheduler.class);
    private final OrderMapper orders;
    private final OrderExpirationService expiration;
    private final OrderExpirationProperties properties;
    private long cursor;
    // 通过构造方法初始化OrderExpirationScheduler，并注入所需依赖
    public OrderExpirationScheduler(OrderMapper orders,OrderExpirationService expiration,OrderExpirationProperties properties) {
        this.orders=orders; this.expiration=expiration; this.properties=properties;
    }
    // 定时分批扫描超时订单，逐笔关闭并记录失败以便后续重试
    @Scheduled(fixedDelayString="${app.order.expiration.check-interval-ms:60000}",
               initialDelayString="${app.order.expiration.initial-delay-ms:60000}")
    public synchronized void closeExpiredOrders() {
        int closed=0;
        for(int batch=0;batch<properties.getMaxBatches();batch++) {
            List<Order> candidates=orders.findExpiredCandidates(properties.getTimeoutMinutes(),cursor,properties.getBatchSize());
            if(candidates.isEmpty()) { cursor=0; break; }
            for(Order candidate:candidates) {
                cursor=Math.max(cursor,candidate.getId());
                try {
                    if(expiration.closeIfExpired(candidate.getOrderNo())) closed++;
                } catch(Exception ex) {
                    // 继续处理编号更大的订单，避免一条异常记录阻塞整批。
                    log.error("Timeout close failed for order {}; transaction rolled back and will retry",candidate.getOrderNo(),ex);
                }
            }
            if(candidates.size()<properties.getBatchSize()) { cursor=0; break; }
        }
        if(closed>0) log.info("Closed {} expired unpaid orders",closed);
    }
}
