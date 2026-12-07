package com.example.minimall.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

@Service
public class ProductImageService {

    private static final long MAX_FILE_SIZE = 2L * 1024 * 1024;
    private static final int MAX_IMAGE_WIDTH = 4096;
    private static final int MAX_IMAGE_HEIGHT = 4096;

    // 校验上传图片的大小、格式和尺寸，并释放解码资源
    public void validateImage(MultipartFile file) {
        BufferedImage image = readValidatedImage(file);
        image.flush();
    }

    // 检查真实图片内容、文件大小和像素尺寸，返回解码后的图片
    BufferedImage readValidatedImage(MultipartFile file) {
        // 先检查空文件，避免后面访问 null。
        if (file == null || file.isEmpty()) {
            throw badRequest("请选择商品图片");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw badRequest("商品图片不能超过2MB");
        }

        // 读取实际内容，不依赖上传者提供的扩展名或 Content-Type。
        try (InputStream input = file.getInputStream();
             ImageInputStream imageInput = new MemoryCacheImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {
                throw badRequest("文件不是可识别的图片，仅支持JPEG和PNG");
            }

            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!"JPEG".equalsIgnoreCase(format)
                        && !"PNG".equalsIgnoreCase(format)) {
                    throw badRequest("商品图片仅支持JPEG和PNG格式");
                }

                reader.setInput(imageInput, true, true);

                // 先检查尺寸，再解码，避免体积小但像素过多的文件占用大量内存。
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0
                        || width > MAX_IMAGE_WIDTH
                        || height > MAX_IMAGE_HEIGHT) {
                    throw badRequest("商品图片宽高均不能超过4096像素");
                }

                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw badRequest("图片无法读取或文件已损坏");
                }
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "图片无法读取或文件已损坏",
                    ex
            );
        }
    }

    // 构造图片参数不合法对应的400异常
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
