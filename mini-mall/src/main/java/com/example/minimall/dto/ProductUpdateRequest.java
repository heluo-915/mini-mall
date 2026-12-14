package com.example.minimall.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ProductUpdateRequest {

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 100, message = "商品名称不能超过100个字符")
    private String name;

    @NotNull(message = "商品价格不能为空")
    @DecimalMin(value = "0.01", message = "商品价格不能低于0.01")
    @Digits(
            integer = 8,
            fraction = 2,
            message = "商品价格最多8位整数、2位小数"
    )
    private BigDecimal price;
    private Long categoryId;
    // 读取修改商品请求中的名称
    public String getName() {
        return name;
    }

    // 设置修改商品请求中的名称
    public void setName(String name) {
        this.name = name;
    }

    // 读取修改商品请求中的商品价格
    public BigDecimal getPrice() {
        return price;
    }

    // 设置修改商品请求中的商品价格
    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    // 读取修改商品请求中的分类编号
    public Long getCategoryId() {
        return categoryId;
    }

    // 设置修改商品请求中的分类编号
    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }
}