package com.example.minimall.dto;

import jakarta.validation.constraints.NotBlank;

public class UserLoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    // 你生成两个字段的 getter、setter

    // 读取登录请求中的用户名
    public String getUsername() {
        return username;
    }

    // 设置登录请求中的用户名
    public void setUsername(String username) {
        this.username = username;
    }

    // 读取登录请求中的请求中传入的密码
    public String getPassword() {
        return password;
    }

    // 设置登录请求中的请求中传入的密码
    public void setPassword(String password) {
        this.password = password;
    }
}