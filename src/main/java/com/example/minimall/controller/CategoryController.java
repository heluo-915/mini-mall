package com.example.minimall.controller;

import com.example.minimall.dto.CategoryCreateRequest;
import com.example.minimall.dto.CategoryCreateResponse;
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

    // 通过构造方法初始化CategoryController，并注入所需依赖
    public CategoryController(
            CategoryService categoryService,
            UserService userService) {
        this.categoryService = categoryService;
        this.userService = userService;
    }
    // 检查当前会话及管理员权限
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
    // 查询全部商品分类供前端展示
    @GetMapping
    public List<Category> findAll(){
        return categoryService.findAll();
    }
    // 校验分类参数与管理员权限，新增分类并以 201 返回编号和名称
    @PostMapping
    public ResponseEntity<CategoryCreateResponse> insert(
            @Valid @RequestBody CategoryCreateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        Category category = categoryService.insert(request);


        CategoryCreateResponse response = new CategoryCreateResponse();
        response.setId(category.getId());
        response.setName(category.getName());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id, HttpServletRequest request) {
        requireAdmin(request);
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
