package com.example.minimall.exception;

public class OrderCancelException extends RuntimeException{

    public OrderCancelException(String message) {
        super(message);
    }
}
