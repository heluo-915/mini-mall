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

    // 读取退款申请中的记录编号
    public Long getId() { return id; }
    // 设置退款申请中的记录编号
    public void setId(Long value) { id = value; }

    // 读取退款申请中的退款申请业务编号
    public String getRequestNo() { return requestNo; }
    // 设置退款申请中的退款申请业务编号
    public void setRequestNo(String value) { requestNo = value; }

    // 读取退款申请中的订单记录编号
    public Long getOrderId() { return orderId; }
    // 设置退款申请中的订单记录编号
    public void setOrderId(Long value) { orderId = value; }

    // 读取退款申请中的订单业务编号
    public String getOrderNo() { return orderNo; }
    // 设置退款申请中的订单业务编号
    public void setOrderNo(String value) { orderNo = value; }

    // 读取退款申请中的用户编号
    public Long getUserId() { return userId; }
    // 设置退款申请中的用户编号
    public void setUserId(Long value) { userId = value; }

    // 读取退款申请中的原支付记录编号
    public Long getPaymentId() { return paymentId; }
    // 设置退款申请中的原支付记录编号
    public void setPaymentId(Long value) { paymentId = value; }

    // 读取退款申请中的流水或申请金额
    public BigDecimal getAmount() { return amount; }
    // 设置退款申请中的流水或申请金额
    public void setAmount(BigDecimal value) { amount = value; }

    // 读取退款申请中的退款申请原因
    public String getReason() { return reason; }
    // 设置退款申请中的退款申请原因
    public void setReason(String value) { reason = value; }

    // 读取退款申请中的退款申请状态
    public String getStatus() { return status; }
    // 设置退款申请中的退款申请状态
    public void setStatus(String value) { status = value; }

    // 读取退款申请中的退款审核说明
    public String getReviewRemark() { return reviewRemark; }
    // 设置退款申请中的退款审核说明
    public void setReviewRemark(String value) { reviewRemark = value; }

    // 读取退款申请中的审核管理员编号
    public Long getReviewerId() { return reviewerId; }
    // 设置退款申请中的审核管理员编号
    public void setReviewerId(Long value) { reviewerId = value; }

    // 读取退款申请中的创建时间
    public LocalDateTime getCreateTime() { return createTime; }
    // 设置退款申请中的创建时间
    public void setCreateTime(LocalDateTime value) { createTime = value; }

    // 读取退款申请中的退款审核时间
    public LocalDateTime getReviewTime() { return reviewTime; }
    // 设置退款申请中的退款审核时间
    public void setReviewTime(LocalDateTime value) { reviewTime = value; }

    // 读取退款申请中的退款完成时间
    public LocalDateTime getRefundTime() { return refundTime; }
    // 设置退款申请中的退款完成时间
    public void setRefundTime(LocalDateTime value) { refundTime = value; }

    // 读取退款申请中的退款尝试流水列表
    public List<RefundPayment> getAttempts() { return attempts; }
    // 设置退款申请中的退款尝试流水列表
    public void setAttempts(List<RefundPayment> value) { attempts = value; }

    // 读取退款申请中的商品明细列表
    public List<OrderItem> getItems() { return items; }
    // 设置退款申请中的商品明细列表
    public void setItems(List<OrderItem> value) { items = value; }
}
