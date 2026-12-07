package com.example.minimall.service;

import com.example.minimall.dto.ProductCreateRequest;
import com.example.minimall.dto.ProductPageResponse;
import com.example.minimall.dto.ProductStatusUpdateRequest;
import com.example.minimall.dto.ProductUpdateRequest;
import com.example.minimall.entity.Product;
import com.example.minimall.exception.ProductNotFoundException;
import com.example.minimall.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {
    private final ProductMapper productMapper;
    private final CategoryService categoryService;
    // 通过构造方法初始化ProductService，并注入所需依赖
    public ProductService(ProductMapper productMapper,CategoryService categoryService) {
        this.productMapper = productMapper;
        this.categoryService=categoryService;
    }

    // 按编号查询商品，不存在时抛出商品不存在异常
    public Product findById(Long id) {
        Product pro=productMapper.findById(id);
        if(pro==null) throw new ProductNotFoundException("商品不存在");
        return pro;
    }
    // 去掉商品名称首尾空格，验证所选分类后新增商品，并返回已回填主键的对象
    @Transactional
    public Product create(ProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.getName().trim());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setCategoryId(request.getCategoryId());
        if(product.getCategoryId()!=null){
            categoryService.lockForProductWrite(product.getCategoryId());
        }
        productMapper.addProduct(product);
        return product;
    }
    // 确认商品存在后修改上下架状态
    public void updateStatus(Long id, ProductStatusUpdateRequest request) {
        findById(id);
        productMapper.updateStatus(id, request.getStatus());
    }

    // 计算分页偏移，查询商品列表和总数并组装分页结果
    public ProductPageResponse findPage(int pageNum, int pageSize, String keyword,Long categoryId) {
        long offset = (pageNum - 1L) * pageSize;
        List<Product> records = productMapper.findPage(offset, pageSize, keyword, categoryId);
        long total = productMapper.count(keyword, categoryId);
        ProductPageResponse productPageResponse=new ProductPageResponse();
        productPageResponse.setRecords(records);
        productPageResponse.setTotal(total);
        productPageResponse.setPageNum(pageNum);
        productPageResponse.setPageSize(pageSize);
        return productPageResponse;
    }
    // 确认商品及分类存在后修改名称、价格和分类
    @Transactional
    public void updateInfo(Long id, ProductUpdateRequest request) {
        // 复用现有方法：商品不存在时抛出异常
        findById(id);
        if(request.getCategoryId()!=null){
            categoryService.lockForProductWrite(request.getCategoryId());
        }
        productMapper.updateInfo(
                id,
                request.getName(),
                request.getPrice(),
                request.getCategoryId()
        );
    }

}
