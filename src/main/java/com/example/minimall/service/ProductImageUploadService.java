package com.example.minimall.service;

import com.example.minimall.entity.Product;
import com.example.minimall.exception.ProductNotFoundException;
import com.example.minimall.mapper.ProductMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductImageUploadService {
    private final ProductMapper productMapper;
    private final ProductImageStorage storage;

    public ProductImageUploadService(ProductMapper productMapper, ProductImageStorage storage) {
        this.productMapper = productMapper;
        this.storage = storage;
    }

    @Transactional
    public String upload(Long productId, MultipartFile file) {
        Product product = productMapper.findById(productId);
        if (product == null) {
            throw new ProductNotFoundException("商品不存在");
        }

        String oldImageUrl = product.getImageUrl();
        String newImageUrl = storage.save(file);
        try {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) {
                        storage.deleteManagedImage(oldImageUrl);
                    } else if (status == STATUS_ROLLED_BACK) {
                        storage.deleteManagedImage(newImageUrl);
                    }
                    // 提交结果未知时保留文件，避免误删数据库可能已引用的新图。
                }
            });
        } catch (RuntimeException ex) {
            storage.deleteManagedImage(newImageUrl);
            throw ex;
        }

        // 旧路径也参与条件，两个并发上传不会静默覆盖彼此。
        int rows = productMapper.updateImage(productId, newImageUrl, oldImageUrl);
        if (rows != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "商品图片已发生变化，请刷新后重试");
        }
        return newImageUrl;
    }
}
