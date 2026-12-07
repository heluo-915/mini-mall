package com.example.minimall.dto;

public class CategoryCreateResponse {
    private Long id;
    private  String name;

    // 读取新增成功后返回的分类编号
    public Long getId() {
        return id;
    }

    // 设置数据库生成的分类编号
    public void setId(Long id) {
        this.id = id;
    }

    // 读取响应中的分类名称
    public String getName() {
        return name;
    }

    // 设置处理首尾空格后的分类名称
    public void setName(String name) {
        this.name = name;
    }
}
