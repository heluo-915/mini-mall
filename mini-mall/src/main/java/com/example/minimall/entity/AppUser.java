package com.example.minimall.entity;

import java.time.LocalDateTime;

public class AppUser {
    private Long id;
    private String username;
    private String passwordHash;
    private String role;
    private LocalDateTime createTime;

    // 读取用户实体中的记录编号
    public Long getId() {
        return id;
    }

    // 设置用户实体中的记录编号
    public void setId(Long id) {
        this.id = id;
    }

    // 读取用户实体中的用户名
    public String getUsername() {
        return username;
    }

    // 设置用户实体中的用户名
    public void setUsername(String username) {
        this.username = username;
    }

    // 读取数据库保存的密码哈希
    public String getPasswordHash() {
        return passwordHash;
    }

    // 设置待保存的密码哈希
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    // 读取用户实体中的用户角色
    public String getRole() {
        return role;
    }

    // 设置用户实体中的用户角色
    public void setRole(String role) {
        this.role = role;
    }

    // 读取用户实体中的创建时间
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    // 设置用户实体中的创建时间
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
