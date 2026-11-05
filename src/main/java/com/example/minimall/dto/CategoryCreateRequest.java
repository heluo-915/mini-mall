package com.example.minimall.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CategoryCreateRequest  {
    @NotBlank(message = "名称不能为空")
    @Size(max = 50, message = "名称不能超过50个字符")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
