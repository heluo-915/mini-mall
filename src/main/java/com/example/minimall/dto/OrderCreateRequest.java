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

    // 创建单商品下单请求对象，并初始化字段
    public OrderCreateRequest() {
    }

    // 创建单商品下单请求对象，并初始化字段
    public OrderCreateRequest(long productId, Integer buyNum) {
        this.productId = productId;
        this.buyNum = buyNum;
    }

    // 读取单商品下单请求中的购买数量
    public Integer getBuyNum() {
        return buyNum;
    }

    // 设置单商品下单请求中的购买数量
    public void setBuyNum(Integer buyNum) {
        this.buyNum = buyNum;
    }

    // 读取单商品下单请求中的商品编号
    public long getProductId() {
        return productId;
    }

    // 设置单商品下单请求中的商品编号
    public void setProductId(long productId) {
        this.productId = productId;
    }
}
