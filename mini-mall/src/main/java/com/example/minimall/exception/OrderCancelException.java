package com.example.minimall.exception;

public class OrderCancelException extends RuntimeException{

    // 创建订单取消失败异常并保存错误信息
    public OrderCancelException(String message) {
        super(message);
    }
}
