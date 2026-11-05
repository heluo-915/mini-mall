package com.example.minimall.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {
    private Long id;
    private String paymentNo;
    private Long orderId;
    private BigDecimal amount;
    private String channel;
    private String status;
    private String channelTradeNo;
    private String failureReason;
    private LocalDateTime createTime;
    private LocalDateTime paidTime;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }

    public String getPaymentNo() { return paymentNo; }
    public void setPaymentNo(String value) { paymentNo = value; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { orderId = value; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { amount = value; }

    public String getChannel() { return channel; }
    public void setChannel(String value) { channel = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }

    public String getChannelTradeNo() { return channelTradeNo; }
    public void setChannelTradeNo(String value) { channelTradeNo = value; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String value) { failureReason = value; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime value) { createTime = value; }

    public LocalDateTime getPaidTime() { return paidTime; }
    public void setPaidTime(LocalDateTime value) { paidTime = value; }
}
