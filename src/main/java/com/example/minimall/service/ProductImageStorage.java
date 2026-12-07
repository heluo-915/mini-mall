package com.example.minimall.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ProductImageStorage {
    private static final Logger log = LoggerFactory.getLogger(ProductImageStorage.class);
    private static final String URL_PREFIX = "/uploads/products/";
    private static final Pattern MANAGED_IMAGE =
            Pattern.compile("^/uploads/products/[a-f0-9]{32}\\.png$");

    private final ProductImageService validator;
    private final Path productDirectory;

    // 注入图片校验服务，并将上传配置转换为商品图片保存目录
    public ProductImageStorage(
            ProductImageService validator,
            @Value("${app.upload-dir:./uploads}") String uploadDirectory) {
        this.validator = validator;
        this.productDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize().resolve("products");
    }

    // 返回商品图片保存目录的绝对路径
    public Path getProductDirectory() {
        return productDirectory;
    }

    // 校验图片后重新编码为PNG，使用随机文件名保存并返回访问路径
    public String save(MultipartFile file) {
        BufferedImage image = validator.readValidatedImage(file);
        String filename = UUID.randomUUID().toString().replace("-", "") + ".png";
        Path target = productDirectory.resolve(filename);
        boolean created = false;

        try {
            Files.createDirectories(productDirectory);
            try (OutputStream output = Files.newOutputStream(
                    target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                created = true;
                if (!ImageIO.write(image, "png", output)) {
                    throw new IOException("PNG encoder unavailable");
                }
            }
            return URL_PREFIX + filename;
        } catch (IOException ex) {
            if (created) {
                deleteManagedImage(URL_PREFIX + filename);
            }
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "图片保存失败，请稍后重试", ex);
        } finally {
            image.flush();
        }
    }

    // 只删除本服务生成的文件，不使用客户端文件名或任意路径。
    // 仅删除本服务生成的受管图片路径，清理失败时记录日志
    public void deleteManagedImage(String imageUrl) {
        if (imageUrl == null || !MANAGED_IMAGE.matcher(imageUrl).matches()) {
            return;
        }
        Path target = productDirectory.resolve(imageUrl.substring(URL_PREFIX.length()));
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            // 清理失败不改变已提交的业务结果，保留日志以便后续清理。
            log.warn("Could not delete product image {}", imageUrl, ex);
        }
    }
}
