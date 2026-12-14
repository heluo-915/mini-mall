package com.example.minimall.exception;

public class ForbiddenException extends RuntimeException {

    // 创建无访问权限异常并保存错误信息
    public ForbiddenException(String message) {
        super(message);
    }
}