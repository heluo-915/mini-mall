package com.example.minimall.exception;

public class OrderNotFoundException extends RuntimeException {

    // 创建订单不存在异常并保存错误信息
    public OrderNotFoundException(String message) {
        super(message);
    }
}