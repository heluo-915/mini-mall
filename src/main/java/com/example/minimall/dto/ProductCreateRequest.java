package com.example.minimall.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class ProductCreateRequest {
    @NotBlank(message = "商品名称不能为空")
    @Size(max = 100, message = "商品名称不能超过100个字符")
    private String name;
    @NotNull(message = "商品价格不能为空")
    @DecimalMin(value = "0.01", message = "价格不能小于0.01")
    @Digits(integer = 8, fraction = 2, message = "最多8位整数，2位小数")
    private BigDecimal price;

    @NotNull(message = "商品库存不能为空")
    @Min(value = 0, message = "商品库存不能小于0")
    private Integer stock;

    private Long categoryId;
    public ProductCreateRequest() {
    }

    public ProductCreateRequest(String name, BigDecimal price, Integer stock,Long categoryId) {
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.categoryId=categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }
}
