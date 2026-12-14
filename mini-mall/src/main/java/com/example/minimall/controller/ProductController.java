package com.example.minimall.controller;

import com.example.minimall.dto.*;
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

    // 通过构造方法初始化ProductController，并注入所需依赖
    public ProductController(
            ProductService productService,
            UserService userService,
            ProductImageUploadService imageUploadService) {
        this.productService = productService;
        this.userService = userService;
        this.imageUploadService = imageUploadService;
    }
    // 检查当前会话并确认操作用户具有管理员权限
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
    // 按商品编号查询商品详情
    @GetMapping("/{id}")
    public Product findById(@PathVariable("id") Long id) {
        return productService.findById(id);
    }
    // 校验分页参数，按关键词和分类查询商品分页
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
    // 校验新增参数与管理员权限，创建商品并以 201 返回编号和名称
    @PostMapping
    public ResponseEntity<ProductCreateResponse> create(
            @Valid @RequestBody ProductCreateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        Product product=productService.create(request);
        ProductCreateResponse productCreateResponse=new ProductCreateResponse();
        productCreateResponse.setId(product.getId());
        productCreateResponse.setName(product.getName());

        return ResponseEntity.status(HttpStatus.CREATED).body(productCreateResponse);
    }

    // 修改指定编号商品的上下架状态（管理员操作）
    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody ProductStatusUpdateRequest request,
            HttpServletRequest httpRequest) {

        requireAdmin(httpRequest);
        productService.updateStatus(id, request);

        return ResponseEntity.noContent().build();
    }
    // 接收商品图片文件，校验管理员权限后上传并返回图片地址
    @PostMapping("/{id}/image")
    public Map<String, String> uploadImage(
            @PathVariable("id") Long id,
            @RequestParam("file") MultipartFile file,
            HttpServletRequest httpRequest) {
        requireAdmin(httpRequest);
        return Map.of("imageUrl", imageUploadService.upload(id, file));
    }

    // 校验管理员权限，修改商品名称、价格和分类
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
