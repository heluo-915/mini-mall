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

    // 读取退款流水中的记录编号
    public Long getId() { return id; }
    // 设置退款流水中的记录编号
    public void setId(Long value) { id = value; }

    // 读取退款流水中的退款流水号
    public String getRefundNo() { return refundNo; }
    // 设置退款流水中的退款流水号
    public void setRefundNo(String value) { refundNo = value; }

    // 读取退款流水中的退款申请记录编号
    public Long getRequestId() { return requestId; }
    // 设置退款流水中的退款申请记录编号
    public void setRequestId(Long value) { requestId = value; }

    // 读取退款流水中的订单记录编号
    public Long getOrderId() { return orderId; }
    // 设置退款流水中的订单记录编号
    public void setOrderId(Long value) { orderId = value; }

    // 读取退款流水中的原支付记录编号
    public Long getPaymentId() { return paymentId; }
    // 设置退款流水中的原支付记录编号
    public void setPaymentId(Long value) { paymentId = value; }

    // 读取退款流水中的流水或申请金额
    public BigDecimal getAmount() { return amount; }
    // 设置退款流水中的流水或申请金额
    public void setAmount(BigDecimal value) { amount = value; }

    // 读取退款流水中的支付或退款渠道
    public String getChannel() { return channel; }
    // 设置退款流水中的支付或退款渠道
    public void setChannel(String value) { channel = value; }

    // 读取退款流水中的退款尝试状态
    public String getStatus() { return status; }
    // 设置退款流水中的退款尝试状态
    public void setStatus(String value) { status = value; }

    // 读取退款流水中的渠道退款交易号
    public String getChannelRefundNo() { return channelRefundNo; }
    // 设置退款流水中的渠道退款交易号
    public void setChannelRefundNo(String value) { channelRefundNo = value; }

    // 读取退款流水中的失败原因
    public String getFailureReason() { return failureReason; }
    // 设置退款流水中的失败原因
    public void setFailureReason(String value) { failureReason = value; }

    // 读取退款流水中的创建时间
    public LocalDateTime getCreateTime() { return createTime; }
    // 设置退款流水中的创建时间
    public void setCreateTime(LocalDateTime value) { createTime = value; }

    // 读取退款流水中的退款完成时间
    public LocalDateTime getRefundTime() { return refundTime; }
    // 设置退款流水中的退款完成时间
    public void setRefundTime(LocalDateTime value) { refundTime = value; }
}
