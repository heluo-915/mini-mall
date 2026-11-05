package com.example.minimall.controller;

import com.example.minimall.dto.CartAddRequest;
import com.example.minimall.dto.CartCheckedRequest;
import com.example.minimall.dto.CartQuantityRequest;
import com.example.minimall.dto.CartResponse;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/cart")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse findAll(HttpServletRequest request) {
        return cartService.findAll(requireUserId(request));
    }

    @PostMapping("/items")
    public Map<String, Long> add(@Valid @RequestBody CartAddRequest body, HttpServletRequest request) {
        return Map.of("id", cartService.add(
                requireUserId(request), body.getProductId(), body.getQuantity().intValueExact()));
    }

    @PutMapping("/items/{id}/quantity")
    public ResponseEntity<Void> updateQuantity(
            @PathVariable("id") Long id,
            @Valid @RequestBody CartQuantityRequest body,
            HttpServletRequest request) {
        cartService.updateQuantity(requireUserId(request), id, body.getQuantity().intValueExact());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/items/{id}/checked")
    public ResponseEntity<Void> updateChecked(
            @PathVariable("id") Long id,
            @Valid @RequestBody CartCheckedRequest body,
            HttpServletRequest request) {
        cartService.updateChecked(requireUserId(request), id, body.getChecked());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/checked")
    public ResponseEntity<Void> updateAllChecked(
            @Valid @RequestBody CartCheckedRequest body,
            HttpServletRequest request) {
        cartService.updateAllChecked(requireUserId(request), body.getChecked());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        cartService.delete(requireUserId(request), id);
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
