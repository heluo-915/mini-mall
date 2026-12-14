package com.example.minimall.exception;

public class ProductNotFoundException extends RuntimeException{
    // 创建商品不存在异常并保存错误信息
    public ProductNotFoundException(String message){
        super(message);
    }
}
