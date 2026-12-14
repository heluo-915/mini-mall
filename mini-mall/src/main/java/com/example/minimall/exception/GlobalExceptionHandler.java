package com.example.minimall.exception;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;


@RestControllerAdvice//集中处理 Controller 请求过程中抛出的异常。
public class GlobalExceptionHandler {
    // 保留业务指定的HTTP状态码，并返回统一的错误消息
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatus(ResponseStatusException ex) {
        String message = ex.getReason() == null ? "请求处理失败" : ex.getReason();
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", message));
    }

    // 将图片文件超限异常转换为413响应和大小限制提示
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> handleUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("message", "上传文件过大，单张商品图片不能超过2MB"));
    }

    // 将缺失上传文件异常转换为400响应
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, String>> handleMissingFile(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", "请选择商品图片"));
    }

    // 将商品不存在异常转换为404响应
    @ExceptionHandler(ProductNotFoundException.class)//指定处理哪一种异常。
    public ResponseEntity<Map<String, String>> handleProductNotFound(ProductNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
    }
    // 汇总DTO字段校验错误，返回400响应
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream().map(error -> error.getDefaultMessage()).collect(Collectors.joining("；"));
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
    // 将下单业务失败转换为409响应
    @ExceptionHandler(OrderCreateException.class)
    public ResponseEntity<Map<String, String>> handleOrderCreate(OrderCreateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", ex.getMessage()));
    }
    // 将订单不存在异常转换为404响应
    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<Map<String,String>> handleOrderNotFound(OrderNotFoundException ex){
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
    }
    // 将订单取消失败转换为409响应
    @ExceptionHandler(OrderCancelException.class)
    public ResponseEntity<Map<String,String>> handleOrderCancel(OrderCancelException ex){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", ex.getMessage()));
    }
    // 将用户名重复异常转换为409响应
    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<Map<String ,String>> handleUsernameAlreadyExist(UsernameAlreadyExistsException ex){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", ex.getMessage()));
    }
    // 将登录失败或未登录异常转换为401响应
    @ExceptionHandler(LoginFailedException.class)
    public ResponseEntity<Map<String ,String>> handleLoginFailed(LoginFailedException ex){
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", ex.getMessage()));
    }
    // 将无权限访问异常转换为403响应
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Map<String ,String>> handleForbidden(ForbiddenException ex){
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", ex.getMessage()));
    }
    // 将分类名称重复异常转换为409响应
    @ExceptionHandler(CategoryAlreadyExistsException.class)
    public ResponseEntity<Map<String,String>> handleCategoryAlreadyExists(CategoryAlreadyExistsException ex){
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", ex.getMessage()));
    }

}
