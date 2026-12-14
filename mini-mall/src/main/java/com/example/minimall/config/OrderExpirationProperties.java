package com.example.minimall.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@ConfigurationProperties(prefix="app.order.expiration")
public class OrderExpirationProperties {
    @Min(1)
    private int timeoutMinutes=30;
    @Min(1) @Max(1000) private int batchSize=100;
    @Min(1) @Max(100) private int maxBatches=10;
    // 读取订单超时配置中的待支付订单超时分钟数
    public int getTimeoutMinutes() { return timeoutMinutes; }
    // 设置订单超时配置中的待支付订单超时分钟数
    public void setTimeoutMinutes(int value) { timeoutMinutes=value; }
    // 读取订单超时配置中的每批扫描的订单数量
    public int getBatchSize() { return batchSize; }
    // 设置订单超时配置中的每批扫描的订单数量
    public void setBatchSize(int value) { batchSize=value; }
    // 读取订单超时配置中的单轮扫描允许处理的最大批数
    public int getMaxBatches() { return maxBatches; }
    // 设置订单超时配置中的单轮扫描允许处理的最大批数
    public void setMaxBatches(int value) { maxBatches=value; }
}
