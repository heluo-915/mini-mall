package com.example.minimall.config;

import com.example.minimall.service.ProductImageStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ProductImageWebConfig implements WebMvcConfigurer {
    private final ProductImageStorage storage;

    // 注入图片存储服务，供静态资源映射使用
    public ProductImageWebConfig(ProductImageStorage storage) {
        this.storage = storage;
    }

    // 将商品图片访问路径映射到本机商品图片保存目录
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = storage.getProductDirectory().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/products/**")
                .addResourceLocations(location)
                .setCachePeriod(3600);
    }
}
