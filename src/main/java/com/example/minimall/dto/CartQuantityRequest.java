package com.example.minimall.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class CartQuantityRequest {
    @NotNull(message = "购买数量不能为空")
    @DecimalMin(value = "1", message = "购买数量须为1到999的整数")
    @DecimalMax(value = "999", message = "购买数量须为1到999的整数")
    @Digits(integer = 3, fraction = 0, message = "购买数量须为整数")
    private BigDecimal quantity;

    // 读取购物车数量修改请求中的购物车商品数量
    public BigDecimal getQuantity() { return quantity; }
    // 设置购物车数量修改请求中的购物车商品数量
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}
