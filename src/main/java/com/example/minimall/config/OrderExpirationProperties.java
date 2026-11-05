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
    @Min(1) private int timeoutMinutes=30;
    @Min(1) @Max(1000) private int batchSize=100;
    @Min(1) @Max(100) private int maxBatches=10;
    public int getTimeoutMinutes() { return timeoutMinutes; }
    public void setTimeoutMinutes(int value) { timeoutMinutes=value; }
    public int getBatchSize() { return batchSize; }
    public void setBatchSize(int value) { batchSize=value; }
    public int getMaxBatches() { return maxBatches; }
    public void setMaxBatches(int value) { maxBatches=value; }
}
