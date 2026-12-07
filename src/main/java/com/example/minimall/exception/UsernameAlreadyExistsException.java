package com.example.minimall.exception;

public class UsernameAlreadyExistsException extends RuntimeException {

    // 创建用户名已存在异常并保存错误信息
    public UsernameAlreadyExistsException(String message) {
        super(message);
    }
}