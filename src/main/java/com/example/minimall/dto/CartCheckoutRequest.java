package com.example.minimall.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
public class CartCheckoutRequest {
 @NotNull(message="请选择收货地址") @Min(value=1,message="收货地址无效")
 private Long addressId;
 // 读取购物车结算请求中的收货地址编号
 public Long getAddressId() { return addressId; }
 // 设置购物车结算请求中的收货地址编号
 public void setAddressId(Long value) { addressId=value; }
}
