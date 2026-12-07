package com.example.minimall.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UserRegisterRequest {
    @NotBlank(message = "用户名不能为空")
    @Pattern(
            regexp = "^[A-Za-z0-9_]{3,50}$",
            message = "用户名须为3到50位字母、数字或下划线"
    )
    private String username;
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 64, message = "密码长度须为8到64位")
    @Pattern(
            regexp = "^[\\x21-\\x7E]+$",
            message = "密码仅支持不含空格的可见ASCII字符"
    )
    private String password;

    // 读取注册请求中的用户名
    public String getUsername() {
        return username;
    }

    // 设置注册请求中的用户名
    public void setUsername(String username) {
        this.username = username;
    }

    // 读取注册请求中的请求中传入的密码
    public String getPassword() {
        return password;
    }

    // 设置注册请求中的请求中传入的密码
    public void setPassword(String password) {
        this.password = password;
    }
}
