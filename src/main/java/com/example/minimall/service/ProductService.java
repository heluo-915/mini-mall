package com.example.minimall.service;

import com.example.minimall.dto.ProductCreateRequest;
import com.example.minimall.dto.ProductPageResponse;
import com.example.minimall.dto.ProductStatusUpdateRequest;
import com.example.minimall.dto.ProductUpdateRequest;
import com.example.minimall.entity.Product;
import com.example.minimall.exception.ProductNotFoundException;
import com.example.minimall.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {
    private final ProductMapper productMapper;
    private final CategoryService categoryService;
    public ProductService(ProductMapper productMapper,CategoryService categoryService) {
        this.productMapper = productMapper;
        this.categoryService=categoryService;
    }

    public Product findById(Long id) {
        Product pro=productMapper.findById(id);
        if(pro==null) throw new ProductNotFoundException("商品不存在");
        return pro;
    }
    public void create(ProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setCategoryId(request.getCategoryId());
        if(product.getCategoryId()!=null){
            categoryService.findById(product.getCategoryId());
        }
        productMapper.addProduct(product);
    }
    public void updateStatus(Long id, ProductStatusUpdateRequest request) {
        findById(id);
        productMapper.updateStatus(id, request.getStatus());
    }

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
    public void updateInfo(Long id, ProductUpdateRequest request) {
        // 复用现有方法：商品不存在时抛出异常
        findById(id);
        if(request.getCategoryId()!=null){
            categoryService.findById(request.getCategoryId());
        }
        productMapper.updateInfo(
                id,
                request.getName(),
                request.getPrice(),
                request.getCategoryId()
        );
    }

}
