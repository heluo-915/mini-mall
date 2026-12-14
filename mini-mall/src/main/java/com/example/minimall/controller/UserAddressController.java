package com.example.minimall.controller;

import com.example.minimall.dto.AddressSaveRequest;
import com.example.minimall.entity.UserAddress;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.UserAddressService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/addresses")
public class UserAddressController {
    private final UserAddressService addressService;

    // 通过构造方法初始化UserAddressController，并注入所需依赖
    public UserAddressController(UserAddressService addressService) {
        this.addressService = addressService;
    }

    // 查询当前用户的全部收货地址
    @GetMapping
    public List<UserAddress> findAll(HttpServletRequest request) {
        return addressService.findAll(requireUserId(request));
    }

    // 校验并新增当前用户的收货地址，返回地址编号
    @PostMapping
    public ResponseEntity<Map<String, Long>> create(
            @Valid @RequestBody AddressSaveRequest body,
            HttpServletRequest request) {
        Long id = addressService.create(requireUserId(request), body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    // 修改当前用户拥有的指定收货地址
    @PutMapping("/{id}")
    public ResponseEntity<Void> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody AddressSaveRequest body,
            HttpServletRequest request) {
        addressService.update(requireUserId(request), id, body);
        return ResponseEntity.noContent().build();
    }

    // 将当前用户的指定地址设为默认地址
    @PatchMapping("/{id}/default")
    public ResponseEntity<Void> setDefault(@PathVariable("id") Long id, HttpServletRequest request) {
        addressService.setDefault(requireUserId(request), id);
        return ResponseEntity.noContent().build();
    }

    // 删除当前用户拥有的指定收货地址
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        addressService.delete(requireUserId(request), id);
        return ResponseEntity.noContent().build();
    }

    // 读取当前会话中的用户编号，未登录时拒绝访问
    private Long requireUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long userId)) {
            throw new LoginFailedException("请先登录");
        }
        return userId;
    }
}
