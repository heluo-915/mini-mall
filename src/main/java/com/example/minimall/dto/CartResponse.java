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

    public List<CartItemView> getItems() { return items; }
    public void setItems(List<CartItemView> items) { this.items = items; }

    public Integer getCheckedItemCount() { return checkedItemCount; }
    public void setCheckedItemCount(Integer checkedItemCount) { this.checkedItemCount = checkedItemCount; }

    public Long getCheckedQuantity() { return checkedQuantity; }
    public void setCheckedQuantity(Long checkedQuantity) { this.checkedQuantity = checkedQuantity; }

    public BigDecimal getCheckedAmount() { return checkedAmount; }
    public void setCheckedAmount(BigDecimal checkedAmount) { this.checkedAmount = checkedAmount; }

    public Integer getInvalidCheckedCount() { return invalidCheckedCount; }
    public void setInvalidCheckedCount(Integer invalidCheckedCount) { this.invalidCheckedCount = invalidCheckedCount; }

    public Boolean getCheckoutReady() { return checkoutReady; }
    public void setCheckoutReady(Boolean checkoutReady) { this.checkoutReady = checkoutReady; }
}
