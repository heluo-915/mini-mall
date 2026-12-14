package com.example.minimall.entity;

import java.time.LocalDateTime;

public class Category {
    private Long id;
    private String name;
    private LocalDateTime createTime;

    // 读取分类实体中的记录编号
    public Long getId() {
        return id;
    }

    // 设置分类实体中的记录编号
    public void setId(Long id) {
        this.id = id;
    }

    // 读取分类实体中的名称
    public String getName() {
        return name;
    }

    // 设置分类实体中的名称
    public void setName(String name) {
        this.name = name;
    }

    // 读取分类实体中的创建时间
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    // 设置分类实体中的创建时间
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
