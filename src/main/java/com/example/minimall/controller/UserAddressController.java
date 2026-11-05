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

    public UserAddressController(UserAddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public List<UserAddress> findAll(HttpServletRequest request) {
        return addressService.findAll(requireUserId(request));
    }

    @PostMapping
    public ResponseEntity<Map<String, Long>> create(
            @Valid @RequestBody AddressSaveRequest body,
            HttpServletRequest request) {
        Long id = addressService.create(requireUserId(request), body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody AddressSaveRequest body,
            HttpServletRequest request) {
        addressService.update(requireUserId(request), id, body);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/default")
    public ResponseEntity<Void> setDefault(@PathVariable("id") Long id, HttpServletRequest request) {
        addressService.setDefault(requireUserId(request), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        addressService.delete(requireUserId(request), id);
        return ResponseEntity.noContent().build();
    }

    private Long requireUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long userId)) {
            throw new LoginFailedException("请先登录");
        }
        return userId;
    }
}
