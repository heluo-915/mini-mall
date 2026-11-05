package com.example.minimall.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Order {
    private String buyerUsername;
    public String getBuyerUsername() { return buyerUsername; }
    public void setBuyerUsername(String value) { buyerUsername=value; }
    private String cancelReason;
    private LocalDateTime paymentDeadline;
    private Boolean paymentExpired;
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String value) { cancelReason=value; }
    public LocalDateTime getPaymentDeadline() { return paymentDeadline; }
    public void setPaymentDeadline(LocalDateTime value) { paymentDeadline=value; }
    public Boolean getPaymentExpired() { return paymentExpired; }
    public void setPaymentExpired(Boolean value) { paymentExpired=value; }
    private RefundRequest latestRefund;
    public RefundRequest getLatestRefund() { return latestRefund; }
    public void setLatestRefund(RefundRequest value) { latestRefund=value; }
    private Payment payment;
    public Payment getPayment() { return payment; }
    public void setPayment(Payment value) { payment = value; }
    private java.util.List<OrderItem> items;
    private OrderShippingAddress shippingAddress;
    public java.util.List<OrderItem> getItems() { return items; }
    public void setItems(java.util.List<OrderItem> value) { items=value; }
    public OrderShippingAddress getShippingAddress() { return shippingAddress; }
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

    public Order() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getProductPrice() {
        return productPrice;
    }

    public void setProductPrice(BigDecimal productPrice) {
        this.productPrice = productPrice;
    }

    public Integer getBuyNum() {
        return buyNum;
    }

    public void setBuyNum(Integer buyNum) {
        this.buyNum = buyNum;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public Integer getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(Integer orderStatus) {
        this.orderStatus = orderStatus;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getCancelTime() {
        return cancelTime;
    }

    public void setCancelTime(LocalDateTime CancelTime) {
        this.cancelTime = CancelTime;
    }
}
