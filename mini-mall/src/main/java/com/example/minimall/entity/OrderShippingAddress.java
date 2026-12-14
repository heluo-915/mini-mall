package com.example.minimall.entity;
import java.math.BigDecimal;
public class OrderShippingAddress {
 private Long orderId;
 // 读取订单地址快照中的订单记录编号
 public Long getOrderId() { return orderId; }
 // 设置订单地址快照中的订单记录编号
 public void setOrderId(Long value) { orderId=value; }
 private String receiverName;
 // 读取订单地址快照中的收货人姓名
 public String getReceiverName() { return receiverName; }
 // 设置订单地址快照中的收货人姓名
 public void setReceiverName(String value) { receiverName=value; }
 private String receiverPhone;
 // 读取订单地址快照中的收货人手机号
 public String getReceiverPhone() { return receiverPhone; }
 // 设置订单地址快照中的收货人手机号
 public void setReceiverPhone(String value) { receiverPhone=value; }
 private String province;
 // 读取订单地址快照中的省份
 public String getProvince() { return province; }
 // 设置订单地址快照中的省份
 public void setProvince(String value) { province=value; }
 private String city;
 // 读取订单地址快照中的城市
 public String getCity() { return city; }
 // 设置订单地址快照中的城市
 public void setCity(String value) { city=value; }
 private String district;
 // 读取订单地址快照中的区县
 public String getDistrict() { return district; }
 // 设置订单地址快照中的区县
 public void setDistrict(String value) { district=value; }
 private String detailAddress;
 // 读取订单地址快照中的详细地址
 public String getDetailAddress() { return detailAddress; }
 // 设置订单地址快照中的详细地址
 public void setDetailAddress(String value) { detailAddress=value; }
}
