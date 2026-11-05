package com.example.minimall.dto;

import jakarta.validation.constraints.NotNull;

public class CartCheckedRequest {
    @NotNull(message = "请选择是否勾选")
    private Boolean checked;

    public Boolean getChecked() { return checked; }
    public void setChecked(Boolean checked) { this.checked = checked; }
}
