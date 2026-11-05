package com.example.minimall.entity;
import java.math.BigDecimal;
public class OrderItem {
 private Long orderId;
 public Long getOrderId() { return orderId; }
 public void setOrderId(Long value) { orderId=value; }
 private Long productId;
 public Long getProductId() { return productId; }
 public void setProductId(Long value) { productId=value; }
 private String productName;
 public String getProductName() { return productName; }
 public void setProductName(String value) { productName=value; }
 private BigDecimal productPrice;
 public BigDecimal getProductPrice() { return productPrice; }
 public void setProductPrice(BigDecimal value) { productPrice=value; }
 private Integer buyNum;
 public Integer getBuyNum() { return buyNum; }
 public void setBuyNum(Integer value) { buyNum=value; }
 private BigDecimal lineAmount;
 public BigDecimal getLineAmount() { return lineAmount; }
 public void setLineAmount(BigDecimal value) { lineAmount=value; }
}
