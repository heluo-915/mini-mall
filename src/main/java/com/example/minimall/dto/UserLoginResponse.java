package com.example.minimall.dto;

public class UserLoginResponse {
    private Long id;
    private String username;
    private String role;

    // 读取登录响应中的记录编号
    public Long getId() {
        return id;
    }

    // 设置登录响应中的记录编号
    public void setId(Long id) {
        this.id = id;
    }

    // 读取登录响应中的用户名
    public String getUsername() {
        return username;
    }

    // 设置登录响应中的用户名
    public void setUsername(String username) {
        this.username = username;
    }

    // 读取登录响应中的用户角色
    public String getRole() {
        return role;
    }

    // 设置登录响应中的用户角色
    public void setRole(String role) {
        this.role = role;
    }
}
