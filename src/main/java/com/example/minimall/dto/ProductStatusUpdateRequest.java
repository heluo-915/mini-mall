package com.example.minimall.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ProductStatusUpdateRequest {
    @NotNull(message = "商品状态不能为空")
    @Min(value = 0,message = "商品状态只能是0（下架）或1（上架）")
    @Max(value = 1,message = "商品状态只能是0（下架）或1（上架）")
    private Integer status;

    public ProductStatusUpdateRequest() {
    }

    public ProductStatusUpdateRequest(Integer status) {
        this.status = status;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
