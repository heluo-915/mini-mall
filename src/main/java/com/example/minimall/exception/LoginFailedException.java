package com.example.minimall.exception;

public class LoginFailedException extends RuntimeException {

    // 创建登录失败或未登录异常并保存错误信息
    public LoginFailedException(String message) {
        super(message);
    }
}