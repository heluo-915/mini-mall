package com.example.minimall.controller;

import com.example.minimall.dto.ProductCreateRequest;
import com.example.minimall.dto.ProductPageResponse;
import com.example.minimall.dto.ProductStatusUpdateRequest;
import com.example.minimall.dto.ProductUpdateRequest;
import com.example.minimall.entity.Product;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.ProductService;
import com.example.minimall.service.ProductImageUploadService;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;
import com.example.minimall.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;


@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;
    private final UserService userService;
    private final ProductImageUploadService imageUploadService;

    public ProductController(
            ProductService productService,
            UserService userService,
            ProductImageUploadService imageUploadService) {
        this.productService = productService;
        this.userService = userService;
        this.imageUploadService = imageUploadService;
    }
    private void requireAdmin(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);

        if (session == null) {
            throw new LoginFailedException("请先登录");
        }

        Long userId = (Long) session.getAttribute("LOGIN_USER_ID");

        if (userId == null) {
            throw new LoginFailedException("请先登录");
        }

        userService.requireAdmin(userId);
    }
    @GetMapping("/{id}")
    public Product findById(@PathVariable("id") Long id) {
        return productService.findById(id);
    }
    @GetMapping
    public ProductPageResponse findPage(@RequestParam(name="pageNum",defaultValue = "1") int pageNum,
                                        @RequestParam(name="pageSize",defaultValue = "10") int pageSize,
                                        @RequestParam(name = "keyword", defaultValue = "") String keyword,
                                        @RequestParam(name = "categoryId", required = false) Long categoryId){
        if(pageNum<1){
            throw  new ResponseStatusException(HttpStatus.BAD_REQUEST, "页码不能小于1");
        }
        if (pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "每页条数必须在1到100之间");
        }
        return productService.findPage(pageNum, pageSize, keyword.trim(), categoryId);
    }
    @PostMapping
    public ResponseEntity<Void> create(
            @Valid @RequestBody ProductCreateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        productService.create(request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody ProductStatusUpdateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        productService.updateStatus(id, request);

        return ResponseEntity.noContent().build();
    }
    @PostMapping("/{id}/image")
    public Map<String, String> uploadImage(
            @PathVariable("id") Long id,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest httpRequest) {
        requireAdmin(httpRequest);
        return Map.of("imageUrl", imageUploadService.upload(id, file));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateInfo(
            @PathVariable Long id,
            @Valid @RequestBody ProductUpdateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        productService.updateInfo(id, request);
    }
}
