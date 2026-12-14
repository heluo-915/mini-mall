package com.example.minimall.exception;

public class CategoryAlreadyExistsException extends RuntimeException {
    // 创建分类重名异常并保存错误信息
    public CategoryAlreadyExistsException(String message){
        super(message);
    }
}
