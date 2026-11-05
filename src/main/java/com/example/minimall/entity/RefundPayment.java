package com.example.minimall.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class RefundPayment {
    private Long id;
    private String refundNo;
    private Long requestId;
    private Long orderId;
    private Long paymentId;
    private BigDecimal amount;
    private String channel;
    private String status;
    private String channelRefundNo;
    private String failureReason;
    private LocalDateTime createTime;
    private LocalDateTime refundTime;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }

    public String getRefundNo() { return refundNo; }
    public void setRefundNo(String value) { refundNo = value; }

    public Long getRequestId() { return requestId; }
    public void setRequestId(Long value) { requestId = value; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { orderId = value; }

    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long value) { paymentId = value; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { amount = value; }

    public String getChannel() { return channel; }
    public void setChannel(String value) { channel = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }

    public String getChannelRefundNo() { return channelRefundNo; }
    public void setChannelRefundNo(String value) { channelRefundNo = value; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String value) { failureReason = value; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime value) { createTime = value; }

    public LocalDateTime getRefundTime() { return refundTime; }
    public void setRefundTime(LocalDateTime value) { refundTime = value; }
}
