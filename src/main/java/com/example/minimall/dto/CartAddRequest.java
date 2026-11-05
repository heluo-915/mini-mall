package com.example.minimall.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class CartAddRequest {
    @NotNull(message = "商品编号不能为空")
    @Min(value = 1, message = "商品编号必须大于0")
    private Long productId;

    @NotNull(message = "购买数量不能为空")
    @DecimalMin(value = "1", message = "购买数量须为1到999的整数")
    @DecimalMax(value = "999", message = "购买数量须为1到999的整数")
    @Digits(integer = 3, fraction = 0, message = "购买数量须为整数")
    private BigDecimal quantity;

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}
