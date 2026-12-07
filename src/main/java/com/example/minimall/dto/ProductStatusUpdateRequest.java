package com.example.minimall.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ProductStatusUpdateRequest {
    @NotNull(message = "商品状态不能为空")
    @Min(value = 0,message = "商品状态只能是0（下架）或1（上架）")
    @Max(value = 1,message = "商品状态只能是0（下架）或1（上架）")
    private Integer status;

    // 创建上下架请求对象，并初始化字段
    public ProductStatusUpdateRequest() {
    }

    // 创建上下架请求对象，并初始化字段
    public ProductStatusUpdateRequest(Integer status) {
        this.status = status;
    }

    // 读取上下架请求中的目标上下架状态
    public Integer getStatus() {
        return status;
    }

    // 设置上下架请求中的目标上下架状态
    public void setStatus(Integer status) {
        this.status = status;
    }
}
