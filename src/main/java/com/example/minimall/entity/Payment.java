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

    // 读取支付流水中的记录编号
    public Long getId() { return id; }
    // 设置支付流水中的记录编号
    public void setId(Long value) { id = value; }

    // 读取支付流水中的支付流水号
    public String getPaymentNo() { return paymentNo; }
    // 设置支付流水中的支付流水号
    public void setPaymentNo(String value) { paymentNo = value; }

    // 读取支付流水中的订单记录编号
    public Long getOrderId() { return orderId; }
    // 设置支付流水中的订单记录编号
    public void setOrderId(Long value) { orderId = value; }

    // 读取支付流水中的流水或申请金额
    public BigDecimal getAmount() { return amount; }
    // 设置支付流水中的流水或申请金额
    public void setAmount(BigDecimal value) { amount = value; }

    // 读取支付流水中的支付或退款渠道
    public String getChannel() { return channel; }
    // 设置支付流水中的支付或退款渠道
    public void setChannel(String value) { channel = value; }

    // 读取支付流水中的支付尝试状态
    public String getStatus() { return status; }
    // 设置支付流水中的支付尝试状态
    public void setStatus(String value) { status = value; }

    // 读取支付流水中的渠道支付交易号
    public String getChannelTradeNo() { return channelTradeNo; }
    // 设置支付流水中的渠道支付交易号
    public void setChannelTradeNo(String value) { channelTradeNo = value; }

    // 读取支付流水中的失败原因
    public String getFailureReason() { return failureReason; }
    // 设置支付流水中的失败原因
    public void setFailureReason(String value) { failureReason = value; }

    // 读取支付流水中的创建时间
    public LocalDateTime getCreateTime() { return createTime; }
    // 设置支付流水中的创建时间
    public void setCreateTime(LocalDateTime value) { createTime = value; }

    // 读取支付流水中的支付完成时间
    public LocalDateTime getPaidTime() { return paidTime; }
    // 设置支付流水中的支付完成时间
    public void setPaidTime(LocalDateTime value) { paidTime = value; }
}
