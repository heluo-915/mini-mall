package com.example.minimall.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CategoryCreateRequest  {
    @NotBlank(message = "名称不能为空")
    @Size(max = 50, message = "名称不能超过50个字符")
    private String name;

    // 读取新增分类请求中的名称
    public String getName() {
        return name;
    }

    // 设置新增分类请求中的名称
    public void setName(String name) {
        this.name = name;
    }
}
