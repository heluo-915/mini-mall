package com.example.minimall.service;

import com.example.minimall.dto.CartItemView;
import com.example.minimall.dto.CartResponse;
import com.example.minimall.entity.CartItem;
import com.example.minimall.entity.Product;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.mapper.AppUserMapper;
import com.example.minimall.mapper.CartMapper;
import com.example.minimall.mapper.ProductMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {
    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final AppUserMapper userMapper;

    public CartService(CartMapper cartMapper, ProductMapper productMapper, AppUserMapper userMapper) {
        this.cartMapper = cartMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public CartResponse findAll(Long userId) {
        if (userMapper.findById(userId) == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
        List<CartItemView> items = cartMapper.findViews(userId);
        int checkedCount = 0;
        long checkedQuantity = 0;
        int invalidCheckedCount = 0;
        BigDecimal checkedAmount = BigDecimal.ZERO.setScale(2);

        for (CartItemView item : items) {
            String reason = null;
            if (item.getProductName() == null) {
                reason = "商品不存在";
            } else if (!Integer.valueOf(1).equals(item.getStatus())) {
                reason = "商品已下架";
            } else if (item.getStock() == null || item.getStock() < item.getQuantity()) {
                reason = "库存不足，请调整数量";
            }
            item.setAvailable(reason == null);
            item.setUnavailableReason(reason);
            item.setLineAmount(item.getProductPrice() == null
                    ? BigDecimal.ZERO.setScale(2)
                    : item.getProductPrice().multiply(BigDecimal.valueOf(item.getQuantity())));

            if (Boolean.TRUE.equals(item.getChecked())) {
                checkedCount++;
                if (Boolean.TRUE.equals(item.getAvailable())) {
                    checkedQuantity += item.getQuantity();
                    checkedAmount = checkedAmount.add(item.getLineAmount());
                } else {
                    invalidCheckedCount++;
                }
            }
        }

        CartResponse response = new CartResponse();
        response.setItems(items);
        response.setCheckedItemCount(checkedCount);
        response.setCheckedQuantity(checkedQuantity);
        response.setCheckedAmount(checkedAmount);
        response.setInvalidCheckedCount(invalidCheckedCount);
        response.setCheckoutReady(checkedCount > 0 && invalidCheckedCount == 0);
        return response;
    }

    @Transactional
    public Long add(Long userId, Long productId, int quantity) {
        lockOwner(userId);
        CartItem item = cartMapper.findByProduct(userId, productId);
        long combined = quantity + (item == null ? 0L : item.getQuantity().longValue());
        if (combined < 1 || combined > 999) {
            throw conflict("同一商品的购物车数量不能超过999件");
        }
        requirePurchasable(productId, (int) combined);

        if (item == null) {
            item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity((int) combined);
            item.setChecked(true);
            cartMapper.insert(item);
        } else {
            cartMapper.mergeQuantity(item.getId(), userId, (int) combined);
        }
        return item.getId();
    }

    @Transactional
    public void updateQuantity(Long userId, Long id, int quantity) {
        lockOwner(userId);
        CartItem item = findOwned(userId, id);
        requirePurchasable(item.getProductId(), quantity);
        cartMapper.updateQuantity(id, userId, quantity);
    }

    @Transactional
    public void updateChecked(Long userId, Long id, boolean checked) {
        lockOwner(userId);
        CartItem item = findOwned(userId, id);
        if (checked) {
            requirePurchasable(item.getProductId(), item.getQuantity());
        }
        cartMapper.updateChecked(id, userId, checked);
    }

    @Transactional
    public void updateAllChecked(Long userId, boolean checked) {
        lockOwner(userId);
        cartMapper.clearChecked(userId);
        if (checked) {
            cartMapper.checkAvailable(userId);
        }
    }

    @Transactional
    public void delete(Long userId, Long id) {
        lockOwner(userId);
        findOwned(userId, id);
        cartMapper.deleteOwned(id, userId);
    }

    private CartItem findOwned(Long userId, Long id) {
        CartItem item = cartMapper.findOwned(id, userId);
        if (item == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "购物车商品不存在");
        }
        return item;
    }

    private void requirePurchasable(Long productId, int quantity) {
        Product product = productMapper.findById(productId);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        if (!Integer.valueOf(1).equals(product.getStatus())) {
            throw conflict("商品已下架");
        }
        if (product.getStock() == null || product.getStock() < quantity) {
            throw conflict("当前库存不足，请减少数量");
        }
    }

    private void lockOwner(Long userId) {
        if (userMapper.lockById(userId) == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
