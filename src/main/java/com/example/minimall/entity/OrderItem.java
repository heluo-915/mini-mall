package com.example.minimall.entity;
import java.math.BigDecimal;
public class OrderItem {
 private Long orderId;
 // 读取订单商品明细中的订单记录编号
 public Long getOrderId() { return orderId; }
 // 设置订单商品明细中的订单记录编号
 public void setOrderId(Long value) { orderId=value; }
 private Long productId;
 // 读取订单商品明细中的商品编号
 public Long getProductId() { return productId; }
 // 设置订单商品明细中的商品编号
 public void setProductId(Long value) { productId=value; }
 private String productName;
 // 读取订单商品明细中的商品名称快照
 public String getProductName() { return productName; }
 // 设置订单商品明细中的商品名称快照
 public void setProductName(String value) { productName=value; }
 private BigDecimal productPrice;
 // 读取订单商品明细中的商品单价快照
 public BigDecimal getProductPrice() { return productPrice; }
 // 设置订单商品明细中的商品单价快照
 public void setProductPrice(BigDecimal value) { productPrice=value; }
 private Integer buyNum;
 // 读取订单商品明细中的购买数量
 public Integer getBuyNum() { return buyNum; }
 // 设置订单商品明细中的购买数量
 public void setBuyNum(Integer value) { buyNum=value; }
 private BigDecimal lineAmount;
 // 读取订单商品明细中的商品行小计金额
 public BigDecimal getLineAmount() { return lineAmount; }
 // 设置订单商品明细中的商品行小计金额
 public void setLineAmount(BigDecimal value) { lineAmount=value; }
}
