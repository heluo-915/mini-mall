package com.example.minimall.exception;

public class OrderCreateException extends RuntimeException {

    public OrderCreateException(String message) {
        super(message);
    }
}