package com.example.minimall.dto;

import java.math.BigDecimal;

public class CartItemView {
    private Long id;
    private Long productId;
    private Integer quantity;
    private Boolean checked;
    private String productName;
    private BigDecimal productPrice;
    private String imageUrl;
    private Integer stock;
    private Integer status;
    private Boolean available;
    private String unavailableReason;
    private BigDecimal lineAmount;

    // 读取购物车展示数据中的记录编号
    public Long getId() { return id; }
    // 设置购物车展示数据中的记录编号
    public void setId(Long id) { this.id = id; }

    // 读取购物车展示数据中的商品编号
    public Long getProductId() { return productId; }
    // 设置购物车展示数据中的商品编号
    public void setProductId(Long productId) { this.productId = productId; }

    // 读取购物车展示数据中的购物车商品数量
    public Integer getQuantity() { return quantity; }
    // 设置购物车展示数据中的购物车商品数量
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    // 读取购物车展示数据中的购物车勾选状态
    public Boolean getChecked() { return checked; }
    // 设置购物车展示数据中的购物车勾选状态
    public void setChecked(Boolean checked) { this.checked = checked; }

    // 读取购物车展示数据中的当前商品名称
    public String getProductName() { return productName; }
    // 设置购物车展示数据中的当前商品名称
    public void setProductName(String productName) { this.productName = productName; }

    // 读取购物车展示数据中的当前商品单价
    public BigDecimal getProductPrice() { return productPrice; }
    // 设置购物车展示数据中的当前商品单价
    public void setProductPrice(BigDecimal productPrice) { this.productPrice = productPrice; }

    // 读取购物车展示数据中的商品图片地址
    public String getImageUrl() { return imageUrl; }
    // 设置购物车展示数据中的商品图片地址
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    // 读取购物车展示数据中的商品库存
    public Integer getStock() { return stock; }
    // 设置购物车展示数据中的商品库存
    public void setStock(Integer stock) { this.stock = stock; }

    // 读取购物车展示数据中的商品上下架状态
    public Integer getStatus() { return status; }
    // 设置购物车展示数据中的商品上下架状态
    public void setStatus(Integer status) { this.status = status; }

    // 读取购物车展示数据中的商品是否可购买
    public Boolean getAvailable() { return available; }
    // 设置购物车展示数据中的商品是否可购买
    public void setAvailable(Boolean available) { this.available = available; }

    // 读取购物车展示数据中的商品不可购买的原因
    public String getUnavailableReason() { return unavailableReason; }
    // 设置购物车展示数据中的商品不可购买的原因
    public void setUnavailableReason(String unavailableReason) { this.unavailableReason = unavailableReason; }

    // 读取购物车展示数据中的商品行小计金额
    public BigDecimal getLineAmount() { return lineAmount; }
    // 设置购物车展示数据中的商品行小计金额
    public void setLineAmount(BigDecimal lineAmount) { this.lineAmount = lineAmount; }
}
