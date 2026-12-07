package com.example.minimall.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Product {
    private long id ;
    private String name;
    private BigDecimal price;
    private Integer stock;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long categoryId;
    private String imageUrl;

    // 创建商品实体对象，并初始化字段
    public Product() {
    }

    // 创建商品实体对象，并初始化字段
    public Product(long id, String name, BigDecimal price, Integer stock, Integer status, LocalDateTime createTime, LocalDateTime updateTime,Long categoryId,String imageUrl) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.status = status;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.categoryId=categoryId;
        this.imageUrl=imageUrl;
    }

    // 读取商品实体中的记录编号
    public long getId() {
        return id;
    }

    // 设置商品实体中的记录编号
    public void setId(long id) {
        this.id = id;
    }

    // 读取商品实体中的名称
    public String getName() {
        return name;
    }

    // 设置商品实体中的名称
    public void setName(String name) {
        this.name = name;
    }

    // 读取商品实体中的商品价格
    public BigDecimal getPrice() {
        return price;
    }

    // 设置商品实体中的商品价格
    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    // 读取商品实体中的商品库存
    public Integer getStock() {
        return stock;
    }

    // 设置商品实体中的商品库存
    public void setStock(Integer stock) {
        this.stock = stock;
    }

    // 读取商品实体中的商品上下架状态
    public Integer getStatus() {
        return status;
    }

    // 设置商品实体中的商品上下架状态
    public void setStatus(Integer status) {
        this.status = status;
    }

    // 读取商品实体中的创建时间
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    // 设置商品实体中的创建时间
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    // 读取商品实体中的更新时间
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    // 设置商品实体中的更新时间
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    // 读取商品实体中的分类编号
    public Long getCategoryId() {
        return categoryId;
    }

    // 设置商品实体中的分类编号
    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    // 读取商品实体中的商品图片地址
    public String getImageUrl() {
        return imageUrl;
    }

    // 设置商品实体中的商品图片地址
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
