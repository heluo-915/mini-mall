package com.example.minimall.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
public class CartCheckoutRequest {
 @NotNull(message="请选择收货地址") @Min(value=1,message="收货地址无效")
 private Long addressId;
 public Long getAddressId() { return addressId; }
 public void setAddressId(Long value) { addressId=value; }
}
