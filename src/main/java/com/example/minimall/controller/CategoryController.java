package com.example.minimall.controller;

import com.example.minimall.dto.CategoryCreateRequest;
import com.example.minimall.entity.Category;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.CategoryService;
import com.example.minimall.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final CategoryService categoryService;
    private final UserService userService;

    public CategoryController(
            CategoryService categoryService,
            UserService userService) {
        this.categoryService = categoryService;
        this.userService = userService;
    }
    private void requireAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            throw new LoginFailedException("请先登录");
        }

        Long userId = (Long) session.getAttribute("LOGIN_USER_ID");

        if (userId == null) {
            throw new LoginFailedException("请先登录");
        }

        userService.requireAdmin(userId);
    }
    @GetMapping
    public List<Category> findAll(){
        return categoryService.findAll();
    }
    @PostMapping
    public ResponseEntity<Void> insert(
            @Valid @RequestBody CategoryCreateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        categoryService.insert(request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
