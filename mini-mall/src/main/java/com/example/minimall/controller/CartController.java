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

    // 通过构造方法初始化CartController，并注入所需依赖
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    // 查询当前用户的购物车及勾选商品汇总
    @GetMapping
    public CartResponse findAll(HttpServletRequest request) {
        return cartService.findAll(requireUserId(request));
    }

    // 将指定商品及数量加入当前用户的购物车
    @PostMapping("/items")
    public Map<String, Long> add(@Valid @RequestBody CartAddRequest body, HttpServletRequest request) {
        return Map.of("id", cartService.add(
                requireUserId(request), body.getProductId(), body.getQuantity().intValueExact()));
    }

    // 修改当前用户购物车中某项商品的数量
    @PutMapping("/items/{id}/quantity")
    public ResponseEntity<Void> updateQuantity(
            @PathVariable("id") Long id,
            @Valid @RequestBody CartQuantityRequest body,
            HttpServletRequest request) {
        cartService.updateQuantity(requireUserId(request), id, body.getQuantity().intValueExact());
        return ResponseEntity.noContent().build();
    }

    // 修改当前用户购物车中某项商品的勾选状态
    @PatchMapping("/items/{id}/checked")
    public ResponseEntity<Void> updateChecked(
            @PathVariable("id") Long id,
            @Valid @RequestBody CartCheckedRequest body,
            HttpServletRequest request) {
        cartService.updateChecked(requireUserId(request), id, body.getChecked());
        return ResponseEntity.noContent().build();
    }

    // 全选可购买商品或取消当前用户购物车的全部勾选
    @PatchMapping("/checked")
    public ResponseEntity<Void> updateAllChecked(
            @Valid @RequestBody CartCheckedRequest body,
            HttpServletRequest request) {
        cartService.updateAllChecked(requireUserId(request), body.getChecked());
        return ResponseEntity.noContent().build();
    }

    // 删除当前用户购物车中的指定记录
    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        cartService.delete(requireUserId(request), id);
        return ResponseEntity.noContent().build();
    }

    // 从会话取得登录用户编号，未登录时抛出异常
    private Long requireUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("LOGIN_USER_ID") instanceof Long userId)) {
            throw new LoginFailedException("请先登录");
        }
        return userId;
    }
}
