package com.example.minimall.controller;

import com.example.minimall.config.ProductImageWebConfig;
import com.example.minimall.exception.ForbiddenException;
import com.example.minimall.exception.GlobalExceptionHandler;
import com.example.minimall.exception.ProductNotFoundException;
import com.example.minimall.service.ProductImageService;
import com.example.minimall.service.ProductImageStorage;
import com.example.minimall.service.ProductImageUploadService;
import com.example.minimall.service.ProductService;
import com.example.minimall.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductImageControllerTest {
    @TempDir
    java.nio.file.Path directory;
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private UserService users;
    private ProductImageUploadService uploads;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().getPropertySources().addFirst(
                new MapPropertySource("image-test", Map.of("app.upload-dir", directory.toString())));
        context.register(WebConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        users = context.getBean(UserService.class);
        uploads = context.getBean(ProductImageUploadService.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void anonymousUploadIsRejected() throws Exception {
        mvc.perform(multipart("/products/11/image").file(image()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("请先登录"));
        verifyNoInteractions(uploads);
    }

    @Test
    void ordinaryUserCannotUpload() throws Exception {
        doThrow(new ForbiddenException("需要管理员权限")).when(users).requireAdmin(1L);
        mvc.perform(multipart("/products/11/image").file(image()).session(session(1L)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(uploads);
    }

    @Test
    void adminUploadReturnsImageUrl() throws Exception {
        when(uploads.upload(eq(11L), any())).thenReturn("/uploads/products/test.png");
        mvc.perform(multipart("/products/11/image").file(image()).session(session(4L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("/uploads/products/test.png"));
        verify(users).requireAdmin(4L);
        verify(uploads).upload(eq(11L), any());
    }

    @Test
    void missingFileReturnsReadableError() throws Exception {
        mvc.perform(multipart("/products/11/image").session(session(4L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择商品图片"));
    }

    @Test
    void missingProductReturnsNotFound() throws Exception {
        when(uploads.upload(eq(999L), any())).thenThrow(new ProductNotFoundException("商品不存在"));
        mvc.perform(multipart("/products/999/image").file(image()).session(session(4L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void oversizedUploadReturns413() throws Exception {
        when(uploads.upload(eq(11L), any())).thenThrow(new MaxUploadSizeExceededException(2L * 1024 * 1024));
        mvc.perform(multipart("/products/11/image").file(image()).session(session(4L)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.message").value(containsString("2MB")));
    }

    @Test
    void storedImageIsPubliclyReadable() throws Exception {
        String url = context.getBean(ProductImageStorage.class).save(image());
        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));
    }

    @Test
    void traversalDoesNotExposeFilesOutsideImageDirectory() throws Exception {
        java.nio.file.Files.writeString(directory.resolve("secret.txt"), "outside-image-directory");
        String body = mvc.perform(get("/uploads/products/../secret.txt"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(body.contains("outside-image-directory"));
    }

    private MockHttpSession session(Long id) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("LOGIN_USER_ID", id);
        return session;
    }

    private MockMultipartFile image() throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return new MockMultipartFile("file", "test.png", "image/png", out.toByteArray());
        } finally {
            image.flush();
        }
    }

    @Configuration
    @EnableWebMvc
    @Import({ProductController.class, GlobalExceptionHandler.class,
            ProductImageWebConfig.class, ProductImageStorage.class, ProductImageService.class})
    static class WebConfig {
        @Bean ProductService products() { return mock(ProductService.class); }
        @Bean UserService users() { return mock(UserService.class); }
        @Bean ProductImageUploadService uploads() { return mock(ProductImageUploadService.class); }
    }
}
