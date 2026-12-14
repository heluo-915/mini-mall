package com.example.minimall.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Order {
    private String buyerUsername;
    // 读取订单实体中的买家用户名
    public String getBuyerUsername() { return buyerUsername; }
    // 设置订单实体中的买家用户名
    public void setBuyerUsername(String value) { buyerUsername=value; }
    private String cancelReason;
    private LocalDateTime paymentDeadline;
    private Boolean paymentExpired;
    // 读取订单实体中的订单关闭原因
    public String getCancelReason() { return cancelReason; }
    // 设置订单实体中的订单关闭原因
    public void setCancelReason(String value) { cancelReason=value; }
    // 读取订单实体中的支付截止时间
    public LocalDateTime getPaymentDeadline() { return paymentDeadline; }
    // 设置订单实体中的支付截止时间
    public void setPaymentDeadline(LocalDateTime value) { paymentDeadline=value; }
    // 读取订单实体中的是否已超过支付期限
    public Boolean getPaymentExpired() { return paymentExpired; }
    // 设置订单实体中的是否已超过支付期限
    public void setPaymentExpired(Boolean value) { paymentExpired=value; }
    private RefundRequest latestRefund;
    // 读取订单实体中的最近一次退款申请
    public RefundRequest getLatestRefund() { return latestRefund; }
    // 设置订单实体中的最近一次退款申请
    public void setLatestRefund(RefundRequest value) { latestRefund=value; }
    private Payment payment;
    // 读取订单实体中的支付记录
    public Payment getPayment() { return payment; }
    // 设置订单实体中的支付记录
    public void setPayment(Payment value) { payment = value; }
    private java.util.List<OrderItem> items;
    private OrderShippingAddress shippingAddress;
    // 读取订单实体中的商品明细列表
    public java.util.List<OrderItem> getItems() { return items; }
    // 设置订单实体中的商品明细列表
    public void setItems(java.util.List<OrderItem> value) { items=value; }
    // 读取订单实体中的订单收货地址快照
    public OrderShippingAddress getShippingAddress() { return shippingAddress; }
    // 设置订单实体中的订单收货地址快照
    public void setShippingAddress(OrderShippingAddress value) { shippingAddress=value; }
    private Long id;
    private String orderNo;
    private Long userId;
    private Long productId;
    private String productName;
    private BigDecimal productPrice;
    private Integer buyNum;
    private BigDecimal totalAmount;
    private Integer orderStatus;
    private LocalDateTime createTime;
    private LocalDateTime cancelTime;

    // 创建订单实体对象，并初始化字段
    public Order() {
    }

    // 读取订单实体中的记录编号
    public Long getId() {
        return id;
    }

    // 设置订单实体中的记录编号
    public void setId(Long id) {
        this.id = id;
    }

    // 读取订单实体中的订单业务编号
    public String getOrderNo() {
        return orderNo;
    }

    // 设置订单实体中的订单业务编号
    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    // 读取订单实体中的用户编号
    public Long getUserId() {
        return userId;
    }

    // 设置订单实体中的用户编号
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    // 读取订单实体中的商品编号
    public Long getProductId() {
        return productId;
    }

    // 设置订单实体中的商品编号
    public void setProductId(Long productId) {
        this.productId = productId;
    }

    // 读取订单实体中的商品名称快照
    public String getProductName() {
        return productName;
    }

    // 设置订单实体中的商品名称快照
    public void setProductName(String productName) {
        this.productName = productName;
    }

    // 读取订单实体中的商品单价快照
    public BigDecimal getProductPrice() {
        return productPrice;
    }

    // 设置订单实体中的商品单价快照
    public void setProductPrice(BigDecimal productPrice) {
        this.productPrice = productPrice;
    }

    // 读取订单实体中的购买数量
    public Integer getBuyNum() {
        return buyNum;
    }

    // 设置订单实体中的购买数量
    public void setBuyNum(Integer buyNum) {
        this.buyNum = buyNum;
    }

    // 读取订单实体中的订单总金额
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    // 设置订单实体中的订单总金额
    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    // 读取订单实体中的订单状态
    public Integer getOrderStatus() {
        return orderStatus;
    }

    // 设置订单实体中的订单状态
    public void setOrderStatus(Integer orderStatus) {
        this.orderStatus = orderStatus;
    }

    // 读取订单实体中的创建时间
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    // 设置订单实体中的创建时间
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    // 读取订单实体中的订单关闭时间
    public LocalDateTime getCancelTime() {
        return cancelTime;
    }

    // 设置订单实体中的订单关闭时间
    public void setCancelTime(LocalDateTime CancelTime) {
        this.cancelTime = CancelTime;
    }
}
