package com.example.minimall.dto;

import jakarta.validation.constraints.NotNull;

public class CartCheckedRequest {
    @NotNull(message = "请选择是否勾选")
    private Boolean checked;

    // 读取购物车勾选请求中的购物车勾选状态
    public Boolean getChecked() { return checked; }
    // 设置购物车勾选请求中的购物车勾选状态
    public void setChecked(Boolean checked) { this.checked = checked; }
}
