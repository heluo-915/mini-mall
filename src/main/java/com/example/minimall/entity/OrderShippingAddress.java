package com.example.minimall.entity;
import java.math.BigDecimal;
public class OrderShippingAddress {
 private Long orderId;
 public Long getOrderId() { return orderId; }
 public void setOrderId(Long value) { orderId=value; }
 private String receiverName;
 public String getReceiverName() { return receiverName; }
 public void setReceiverName(String value) { receiverName=value; }
 private String receiverPhone;
 public String getReceiverPhone() { return receiverPhone; }
 public void setReceiverPhone(String value) { receiverPhone=value; }
 private String province;
 public String getProvince() { return province; }
 public void setProvince(String value) { province=value; }
 private String city;
 public String getCity() { return city; }
 public void setCity(String value) { city=value; }
 private String district;
 public String getDistrict() { return district; }
 public void setDistrict(String value) { district=value; }
 private String detailAddress;
 public String getDetailAddress() { return detailAddress; }
 public void setDetailAddress(String value) { detailAddress=value; }
}
