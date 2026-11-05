package com.example.minimall.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class OrderCreateRequest {
    @NotNull(message = "商品ID不能为空")
    @Min(value = 1, message = "商品ID必须大于0")
    private Long productId;
    @NotNull(message = "商品数量部能为空")
    @Min(value = 1,message = "至少选择一件商品")
    private Integer buyNum;

    public OrderCreateRequest() {
    }

    public OrderCreateRequest(long productId, Integer buyNum) {
        this.productId = productId;
        this.buyNum = buyNum;
    }

    public Integer getBuyNum() {
        return buyNum;
    }

    public void setBuyNum(Integer buyNum) {
        this.buyNum = buyNum;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }
}
