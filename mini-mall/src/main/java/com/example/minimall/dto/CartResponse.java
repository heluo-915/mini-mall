package com.example.minimall.dto;

import java.math.BigDecimal;
import java.util.List;

public class CartResponse {
    private List<CartItemView> items;
    private Integer checkedItemCount;
    private Long checkedQuantity;
    private BigDecimal checkedAmount;
    private Integer invalidCheckedCount;
    private Boolean checkoutReady;

    // 读取购物车汇总响应中的商品明细列表
    public List<CartItemView> getItems() { return items; }
    // 设置购物车汇总响应中的商品明细列表
    public void setItems(List<CartItemView> items) { this.items = items; }

    // 读取购物车汇总响应中的已勾选商品种数
    public Integer getCheckedItemCount() { return checkedItemCount; }
    // 设置购物车汇总响应中的已勾选商品种数
    public void setCheckedItemCount(Integer checkedItemCount) { this.checkedItemCount = checkedItemCount; }

    // 读取购物车汇总响应中的勾选且可购买的商品总件数
    public Long getCheckedQuantity() { return checkedQuantity; }
    // 设置购物车汇总响应中的勾选且可购买的商品总件数
    public void setCheckedQuantity(Long checkedQuantity) { this.checkedQuantity = checkedQuantity; }

    // 读取购物车汇总响应中的勾选且可购买商品的合计金额
    public BigDecimal getCheckedAmount() { return checkedAmount; }
    // 设置购物车汇总响应中的勾选且可购买商品的合计金额
    public void setCheckedAmount(BigDecimal checkedAmount) { this.checkedAmount = checkedAmount; }

    // 读取购物车汇总响应中的已勾选但不可购买的商品种数
    public Integer getInvalidCheckedCount() { return invalidCheckedCount; }
    // 设置购物车汇总响应中的已勾选但不可购买的商品种数
    public void setInvalidCheckedCount(Integer invalidCheckedCount) { this.invalidCheckedCount = invalidCheckedCount; }

    // 读取购物车汇总响应中的是否满足购物车结算条件
    public Boolean getCheckoutReady() { return checkoutReady; }
    // 设置购物车汇总响应中的是否满足购物车结算条件
    public void setCheckoutReady(Boolean checkoutReady) { this.checkoutReady = checkoutReady; }
}
