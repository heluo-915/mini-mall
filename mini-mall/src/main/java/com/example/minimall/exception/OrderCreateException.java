package com.example.minimall.exception;

public class OrderCreateException extends RuntimeException {

    // 创建下单失败异常并保存错误信息
    public OrderCreateException(String message) {
        super(message);
    }
}