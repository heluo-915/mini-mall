package com.example.minimall.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class RefundRequest {
    private Long id;
    private String requestNo;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long paymentId;
    private BigDecimal amount;
    private String reason;
    private String status;
    private String reviewRemark;
    private Long reviewerId;
    private LocalDateTime createTime;
    private LocalDateTime reviewTime;
    private LocalDateTime refundTime;
    private List<RefundPayment> attempts;
    private List<OrderItem> items;

    public Long getId() { return id; }
    public void setId(Long value) { id = value; }

    public String getRequestNo() { return requestNo; }
    public void setRequestNo(String value) { requestNo = value; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { orderId = value; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { orderNo = value; }

    public Long getUserId() { return userId; }
    public void setUserId(Long value) { userId = value; }

    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long value) { paymentId = value; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { amount = value; }

    public String getReason() { return reason; }
    public void setReason(String value) { reason = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }

    public String getReviewRemark() { return reviewRemark; }
    public void setReviewRemark(String value) { reviewRemark = value; }

    public Long getReviewerId() { return reviewerId; }
    public void setReviewerId(Long value) { reviewerId = value; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime value) { createTime = value; }

    public LocalDateTime getReviewTime() { return reviewTime; }
    public void setReviewTime(LocalDateTime value) { reviewTime = value; }

    public LocalDateTime getRefundTime() { return refundTime; }
    public void setRefundTime(LocalDateTime value) { refundTime = value; }

    public List<RefundPayment> getAttempts() { return attempts; }
    public void setAttempts(List<RefundPayment> value) { attempts = value; }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> value) { items = value; }
}
