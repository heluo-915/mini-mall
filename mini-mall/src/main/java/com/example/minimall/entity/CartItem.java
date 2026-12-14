package com.example.minimall.entity;

public class CartItem {
    private Long id;
    private Long userId;
    private Long productId;
    private Integer quantity;
    private Boolean checked;

    // 读取购物车记录中的记录编号
    public Long getId() { return id; }
    // 设置购物车记录中的记录编号
    public void setId(Long id) { this.id = id; }

    // 读取购物车记录中的用户编号
    public Long getUserId() { return userId; }
    // 设置购物车记录中的用户编号
    public void setUserId(Long userId) { this.userId = userId; }

    // 读取购物车记录中的商品编号
    public Long getProductId() { return productId; }
    // 设置购物车记录中的商品编号
    public void setProductId(Long productId) { this.productId = productId; }

    // 读取购物车记录中的购物车商品数量
    public Integer getQuantity() { return quantity; }
    // 设置购物车记录中的购物车商品数量
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    // 读取购物车记录中的购物车勾选状态
    public Boolean getChecked() { return checked; }
    // 设置购物车记录中的购物车勾选状态
    public void setChecked(Boolean checked) { this.checked = checked; }
}
